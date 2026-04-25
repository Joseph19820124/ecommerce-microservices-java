#!/usr/bin/env node
import 'source-map-support/register';
import * as cdk from 'aws-cdk-lib';
import { join } from 'node:path';
import { ECommerceStack } from '../lib/ecommerce-stack';

const app = new cdk.App();

const repoRoot = join(__dirname, '..', '..', '..');

new ECommerceStack(app, 'ECommerceEcsStack', {
  repoRoot,
  env: {
    account: process.env.CDK_DEFAULT_ACCOUNT,
    region: process.env.CDK_DEFAULT_REGION ?? 'us-east-1',
  },
  description: 'E-commerce microservices on ECS Fargate (Java 25 / Spring Boot 4)',
});

app.synth();
