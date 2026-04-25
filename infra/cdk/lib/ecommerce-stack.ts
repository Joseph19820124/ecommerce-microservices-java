import * as cdk from 'aws-cdk-lib';
import * as ec2 from 'aws-cdk-lib/aws-ec2';
import * as ecs from 'aws-cdk-lib/aws-ecs';
import * as elbv2 from 'aws-cdk-lib/aws-elasticloadbalancingv2';
import * as iam from 'aws-cdk-lib/aws-iam';
import * as logs from 'aws-cdk-lib/aws-logs';
import * as s3_assets from 'aws-cdk-lib/aws-s3-assets';
import { join } from 'node:path';
import { Construct } from 'constructs';

export interface ECommerceStackProps extends cdk.StackProps {
  readonly repoRoot: string;
}

const MICROSERVICES = [
  { id: 'Auth', module: 'auth-service', patterns: ['/auth*'], health: '/auth/actuator/health', priority: 10 },
  { id: 'User', module: 'user-service', patterns: ['/user*'], health: '/user/actuator/health', priority: 20 },
  { id: 'Product', module: 'product-service', patterns: ['/product*'], health: '/product/actuator/health', priority: 30 },
  { id: 'Cart', module: 'cart-service', patterns: ['/cart*'], health: '/cart/actuator/health', priority: 40 },
  { id: 'Order', module: 'order-service', patterns: ['/order*'], health: '/order/actuator/health', priority: 50 },
  { id: 'Inventory', module: 'inventory-service', patterns: ['/inventory*'], health: '/inventory/actuator/health', priority: 60 },
  { id: 'Payment', module: 'payment-service', patterns: ['/payment*'], health: '/payment/actuator/health', priority: 70 },
  { id: 'Notification', module: 'notification-service', patterns: ['/notification*'], health: '/notification/actuator/health', priority: 80 },
  { id: 'Shipping', module: 'shipping-service', patterns: ['/shipping*'], health: '/shipping/actuator/health', priority: 90 },
  { id: 'Search', module: 'search-service', patterns: ['/search*'], health: '/search/actuator/health', priority: 100 },
] as const;

const JAR_VERSION = '1.0.0-SNAPSHOT';

export class ECommerceStack extends cdk.Stack {
  constructor(scope: Construct, id: string, props: ECommerceStackProps) {
    super(scope, id, props);

    const vpc = new ec2.Vpc(this, 'Vpc', {
      maxAzs: 2,
      natGateways: 0,
      subnetConfiguration: [
        {
          name: 'Public',
          subnetType: ec2.SubnetType.PUBLIC,
          cidrMask: 24,
        },
      ],
    });

    const cluster = new ecs.Cluster(this, 'Cluster', {
      vpc,
      containerInsightsV2: ecs.ContainerInsights.ENHANCED,
    });

    const executionRole = new iam.Role(this, 'TaskExecutionRole', {
      assumedBy: new iam.ServicePrincipal('ecs-tasks.amazonaws.com'),
      managedPolicies: [
        iam.ManagedPolicy.fromAwsManagedPolicyName('service-role/AmazonECSTaskExecutionRolePolicy'),
      ],
    });

    const taskRole = new iam.Role(this, 'TaskRole', {
      assumedBy: new iam.ServicePrincipal('ecs-tasks.amazonaws.com'),
    });

    const logGroup = new logs.LogGroup(this, 'ServiceLogs', {
      retention: logs.RetentionDays.ONE_WEEK,
      removalPolicy: cdk.RemovalPolicy.DESTROY,
    });

    const alb = new elbv2.ApplicationLoadBalancer(this, 'Alb', {
      vpc,
      internetFacing: true,
      vpcSubnets: { subnetType: ec2.SubnetType.PUBLIC },
    });

    const listener = alb.addListener('Http', {
      port: 80,
      open: true,
      defaultAction: elbv2.ListenerAction.fixedResponse(404, {
        contentType: 'text/plain',
        messageBody:
          'No route. Use path prefixes: /auth, /user, /product, /cart, /order, /inventory, /payment, /notification, /shipping, /search',
      }),
    });

    const gatewayBase = `http://${alb.loadBalancerDnsName}`;

    const peerEnvFor = (module: string): Record<string, string> => {
      switch (module) {
        case 'cart-service':
          return { ECOMMERCE_PEERS_PRODUCT_URL: `${gatewayBase}/product` };
        case 'order-service':
          return {
            ECOMMERCE_PEERS_CART_URL: `${gatewayBase}/cart`,
            ECOMMERCE_PEERS_INVENTORY_URL: `${gatewayBase}/inventory`,
            ECOMMERCE_PEERS_PAYMENT_URL: `${gatewayBase}/payment`,
            ECOMMERCE_PEERS_SHIPPING_URL: `${gatewayBase}/shipping`,
            ECOMMERCE_PEERS_NOTIFICATION_URL: `${gatewayBase}/notification`,
          };
        case 'search-service':
          return { ECOMMERCE_PEERS_PRODUCT_URL: `${gatewayBase}/product` };
        default:
          return {};
      }
    };

    for (const svc of MICROSERVICES) {
      const jarPath = join(props.repoRoot, svc.module, 'target', `${svc.module}-${JAR_VERSION}.jar`);
      const jarAsset = new s3_assets.Asset(this, `${svc.id}Jar`, {
        path: jarPath,
      });
      jarAsset.grantRead(taskRole);

      const taskDefinition = new ecs.FargateTaskDefinition(this, `${svc.id}TaskDef`, {
        cpu: 512,
        memoryLimitMiB: 1024,
        executionRole,
        taskRole,
        runtimePlatform: {
          cpuArchitecture: ecs.CpuArchitecture.X86_64,
          operatingSystemFamily: ecs.OperatingSystemFamily.LINUX,
        },
      });

      const region = cdk.Stack.of(this).region;

      taskDefinition.addContainer(`${svc.id}Container`, {
        image: ecs.ContainerImage.fromRegistry('eclipse-temurin:25-jre-alpine'),
        logging: ecs.LogDrivers.awsLogs({
          logGroup,
          streamPrefix: svc.module,
        }),
        portMappings: [{ containerPort: 8080, protocol: ecs.Protocol.TCP }],
        essential: true,
        environment: {
          AWS_DEFAULT_REGION: region,
          JAR_BUCKET: jarAsset.s3BucketName,
          JAR_KEY: jarAsset.s3ObjectKey,
          ...peerEnvFor(svc.module),
        },
        entryPoint: ['/bin/sh', '-c'],
        command: [
          'set -eux; apk add --no-cache aws-cli wget; aws s3 cp "s3://${JAR_BUCKET}/${JAR_KEY}" /app/app.jar; exec java -jar /app/app.jar',
        ],
        healthCheck: {
          command: [
            'CMD-SHELL',
            `wget -q -O /dev/null http://127.0.0.1:8080${svc.health} || exit 1`,
          ],
          interval: cdk.Duration.seconds(30),
          timeout: cdk.Duration.seconds(5),
          retries: 3,
          startPeriod: cdk.Duration.seconds(120),
        },
      });

      const serviceSg = new ec2.SecurityGroup(this, `${svc.id}ServiceSg`, {
        vpc,
        description: `Fargate tasks for ${svc.module}`,
        allowAllOutbound: true,
      });

      const fargateService = new ecs.FargateService(this, `${svc.id}Service`, {
        cluster,
        taskDefinition,
        desiredCount: 1,
        assignPublicIp: true,
        vpcSubnets: { subnetType: ec2.SubnetType.PUBLIC },
        securityGroups: [serviceSg],
        circuitBreaker: { rollback: true },
        minHealthyPercent: 50,
        maxHealthyPercent: 200,
      });

      const targetGroup = new elbv2.ApplicationTargetGroup(this, `${svc.id}Tg`, {
        vpc,
        protocol: elbv2.ApplicationProtocol.HTTP,
        port: 8080,
        targetType: elbv2.TargetType.IP,
        deregistrationDelay: cdk.Duration.seconds(10),
        healthCheck: {
          enabled: true,
          path: svc.health,
          healthyHttpCodes: '200',
          interval: cdk.Duration.seconds(30),
          timeout: cdk.Duration.seconds(5),
          healthyThresholdCount: 2,
          unhealthyThresholdCount: 5,
        },
      });

      fargateService.attachToApplicationTargetGroup(targetGroup);
      fargateService.connections.allowFrom(alb, ec2.Port.tcp(8080), 'ALB to service');

      listener.addAction(`${svc.id}Forward`, {
        priority: svc.priority,
        conditions: [elbv2.ListenerCondition.pathPatterns([...svc.patterns])],
        action: elbv2.ListenerAction.forward([targetGroup]),
      });
    }

    new cdk.CfnOutput(this, 'LoadBalancerDns', {
      value: alb.loadBalancerDnsName,
      description: 'Public ALB DNS — call e.g. http://DNS/product/api/v1/info',
    });

    new cdk.CfnOutput(this, 'ClusterName', {
      value: cluster.clusterName,
    });
  }
}
