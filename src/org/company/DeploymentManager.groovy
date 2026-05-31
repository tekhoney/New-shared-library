package org.company

class DeploymentManager implements Serializable {
    
    private def steps
    private String env
    private String appName = "attendance"

    // Constructor accepting the Jenkins pipeline context and environment
    DeploymentManager(def steps, String env) {
        this.steps = steps
        this.env = env.toLowerCase()
    }

    // Validate if the environment is supported
    def validate() {
        steps.stage("Validate Environment") {
            steps.echo "Checking prerequisites for ${appName}..."
            if (!(env in ['dev', 'staging', 'prod'])) {
                steps.error "Deployment failed: Unsupported environment '${env}'!"
            }
            steps.echo "Validation successful for [${env.toUpperCase()}] environment."
        }
    }

    // Core Deployment Logic using live kubectl commands
    def deploy() {
        steps.stage("Deploy to ${env.toUpperCase()}") {
            steps.echo "Deploying ${appName} to ${env} environment..."
            
            // Switch statement to handle environment specific targets
            switch(env) {
                case 'dev':
                    steps.sh "kubectl apply -f attendance/k8s/attendance-dev.yaml --namespace=dev"
                    break
                case 'staging':
                    steps.sh "kubectl apply -f attendance/k8s/attendance-stage.yaml --namespace=staging"
                    break
                case 'prod':
                    steps.sh "kubectl apply -f attendance/k8s/attendance-prod.yaml --namespace=prod"
                    break
            }
        }
    }

    // ACTIVE Rollback Logic using the Recreate strategy
    def rollback() {
        steps.stage("Rollback - Active Recreate Strategy") {
            steps.echo "🚨 ACTIVE ROLLBACK INITIATED: Recreating ${appName} in environment: [${env.toUpperCase()}]"
            
            // 1. Forcefully delete the failing deployment to clear out bad pods or hung states
            steps.echo "Deleting broken deployment instances..."
            steps.sh "kubectl delete deployment ${appName}-deployment --namespace=${env} --ignore-not-found=true"
            
            // 2. Apply the last-known stable configuration blueprint
            steps.echo "Applying last known stable configuration..."
            steps.sh "kubectl apply -f attendance/k8s/attendance-${env}-stable.yaml --namespace=${env}"
            
            steps.echo "Success! ${appName} has been completely recreated and restored in ${env}."
        }
    }
}
