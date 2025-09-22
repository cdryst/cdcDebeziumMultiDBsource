#!/bin/bash

# Wait for LocalStack to be ready using a simple sleep approach
echo "Waiting for LocalStack to be ready..."
sleep 30

echo "LocalStack should be ready. Initializing S3 buckets for AWS services..."

# Create S3 buckets for CloudWatch, Logs, and X-Ray with retry logic
for i in {1..2}; do
  echo "Attempt $i: Creating S3 buckets..."
  
  if aws --endpoint-url=http://localhost:4566 s3 mb s3://cloudwatch 2>/dev/null; then
    echo "CloudWatch bucket created successfully"
  else
    echo "CloudWatch bucket may already exist or service not ready"
  fi
  
  if aws --endpoint-url=http://localhost:4566 s3 mb s3://logs 2>/dev/null; then
    echo "Logs bucket created successfully"
  else
    echo "Logs bucket may already exist or service not ready"
  fi
  
  if aws --endpoint-url=http://localhost:4566 s3 mb s3://xray 2>/dev/null; then
    echo "X-Ray bucket created successfully"
  else
    echo "X-Ray bucket may already exist or service not ready"
  fi
  
  # Check if at least one bucket creation succeeded
  if aws --endpoint-url=http://localhost:4566 s3 ls 2>/dev/null | grep -q "cloudwatch\|logs\|xray"; then
    echo "S3 service is working, bucket initialization completed!"
    break
  else
    echo "S3 service not ready yet, waiting 10 seconds before retry..."
    sleep 10
  fi
done

echo "S3 bucket initialization process completed!"
