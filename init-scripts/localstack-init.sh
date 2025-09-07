#!/bin/bash

# Wait for LocalStack to be ready
echo "Waiting for LocalStack to be ready..."
until curl -s http://localhost:4566/_localstack/health | grep -q "cloudwatch.*running"; do
  echo "Waiting for LocalStack services..."
  sleep 2
done

echo "LocalStack is ready. Initializing S3 buckets for AWS services..."

# Create S3 buckets for CloudWatch, Logs, and X-Ray
aws --endpoint-url=http://localhost:4566 s3 mb s3://cloudwatch
aws --endpoint-url=http://localhost:4566 s3 mb s3://logs  
aws --endpoint-url=http://localhost:4566 s3 mb s3://xray

echo "All S3 buckets created successfully!"
