#!/usr/bin/env bash
set -e

# AURA Production AWS Deployment Script

AWS_REGION="${AWS_REGION:-us-east-1}"
ECR_REPO_NAME="${ECR_REPO_NAME:-aura-server}"
IMAGE_TAG="${IMAGE_TAG:-latest}"

echo "🚀 Starting AURA Production Deployment to AWS..."

# 1. Verify AWS CLI availability
if ! command -v aws &> /dev/null; then
    echo "❌ AWS CLI is not installed. Please install aws-cli to proceed."
    exit 1
fi

# 2. Get AWS Account ID
AWS_ACCOUNT_ID=$(aws sts get-caller-identity --query Account --output text)
ECR_URI="${AWS_ACCOUNT_ID}.dkr.ecr.${AWS_REGION}.amazonaws.com/${ECR_REPO_NAME}"

echo "📦 Target ECR Repository: ${ECR_URI}:${IMAGE_TAG}"

# 3. Authenticate Docker with Amazon ECR
aws ecr get-login-password --region "${AWS_REGION}" | docker login --username AWS --password-stdin "${AWS_ACCOUNT_ID}.dkr.ecr.${AWS_REGION}.amazonaws.com"

# 4. Build Docker image
echo "🔨 Building Docker image..."
docker build -t "${ECR_REPO_NAME}:${IMAGE_TAG}" .

# 5. Tag and push to ECR
echo "🏷️ Tagging and pushing image to ECR..."
docker tag "${ECR_REPO_NAME}:${IMAGE_TAG}" "${ECR_URI}:${IMAGE_TAG}"
docker push "${ECR_URI}:${IMAGE_TAG}"

echo "✅ AURA Server image successfully pushed to AWS ECR!"
echo "➡️ Update your AWS ECS service or EC2 deployment to use image: ${ECR_URI}:${IMAGE_TAG}"
