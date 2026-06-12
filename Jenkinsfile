pipeline {
    agent any

    parameters {
        choice(
            name: 'SERVICE_MODULE',
            choices: ['auth-service', 'loan-service', 'underwriting-service', 'api-gateway'],
            description: 'Which service to build and deploy'
        )
    }

    environment {
        AWS_REGION     = 'us-east-1'
        AWS_ACCOUNT_ID = credentials('aws-account-id')
        ECR_REGISTRY   = "${AWS_ACCOUNT_ID}.dkr.ecr.${AWS_REGION}.amazonaws.com"
        IMAGE_TAG      = "${env.GIT_COMMIT?.take(8) ?: 'latest'}"
    }

    stages {
        stage('Checkout') {
            steps {
                checkout scm
            }
        }

        stage('Build & Test') {
            steps {
                sh "mvn -pl ${params.SERVICE_MODULE} -am clean verify -DskipITs=false"
            }
            post {
                always {
                    junit allowEmptyResults: true, testResults: '**/target/surefire-reports/*.xml'
                }
            }
        }

        stage('Docker Build') {
            steps {
                dir("${params.SERVICE_MODULE}") {
                    sh "docker build -t ${ECR_REGISTRY}/loanflow-${params.SERVICE_MODULE}:${IMAGE_TAG} ."
                    sh "docker tag ${ECR_REGISTRY}/loanflow-${params.SERVICE_MODULE}:${IMAGE_TAG} ${ECR_REGISTRY}/loanflow-${params.SERVICE_MODULE}:latest"
                }
            }
        }

        stage('Push to ECR') {
            steps {
                sh "aws ecr get-login-password --region ${AWS_REGION} | docker login --username AWS --password-stdin ${ECR_REGISTRY}"
                sh "docker push ${ECR_REGISTRY}/loanflow-${params.SERVICE_MODULE}:${IMAGE_TAG}"
                sh "docker push ${ECR_REGISTRY}/loanflow-${params.SERVICE_MODULE}:latest"
            }
        }

        stage('Deploy to EKS') {
            steps {
                sh """
                    kubectl set image deployment/${params.SERVICE_MODULE} \
                        ${params.SERVICE_MODULE}=${ECR_REGISTRY}/loanflow-${params.SERVICE_MODULE}:${IMAGE_TAG} \
                        --namespace loanflow \
                        --record
                """
                sh "kubectl rollout status deployment/${params.SERVICE_MODULE} --namespace loanflow --timeout=120s"
            }
        }
    }

    post {
        success {
            echo "Successfully deployed ${params.SERVICE_MODULE}:${IMAGE_TAG}"
        }
        failure {
            echo "Pipeline failed for ${params.SERVICE_MODULE}:${IMAGE_TAG}"
        }
    }
}
