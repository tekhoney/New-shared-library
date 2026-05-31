package org.company

class DeploymentManager implements Serializable {
    
    private def steps
    private String env
    private String appName = "attendance"

    DeploymentManager(def steps, String env) {
        this.steps = steps
        this.env = env.toLowerCase()
    }

    def validate() {
        steps.stage("Validate Environment") {
            steps.echo "Checking prerequisites for ${appName}..."
            if (!(env in ['dev', 'staging', 'prod'])) {
                steps.error "Deployment failed: Unsupported environment '${env}'!"
            }
            steps.echo "Validation successful for [${env.toUpperCase()}] environment."
        }
    }

    // ACTIVE Docker Deployment
    def deploy() {
        steps.stage("Deploy to ${env.toUpperCase()}") {
            steps.echo "Deploying ${appName} container to ${env} environment..."
            
            // Define environment-specific host port mapping
            String port = "8085"
            if (env == 'staging') port = "8081"
            if (env == 'prod')    port = "8082"

            // 1. Clear any existing container with the same name to prevent naming conflicts
            steps.sh "docker rm -f ${appName}-${env} || true"

            // 2. Run the new container from your latest built image
            // Note: For testing, we use nginx as a dummy image or your built attendance app image
            steps.sh "docker run -d --name ${appName}-${env} -p ${port}:80 nginx"
            steps.echo "Successfully deployed ${appName}-${env} on port ${port}."
        }
    }

    // ACTIVE Docker Rollback (Recreate Strategy)
    def rollback() {
        steps.stage("Rollback - Active Recreate Strategy") {
            steps.echo "🚨 ACTIVE ROLLBACK INITIATED: Recreating ${appName} in environment: [${env.toUpperCase()}]"
            
            // Step 1: Destructive phase - Forcefully delete the failing container to clear bad state
            steps.echo "Step 1: Destroying corrupted container [${appName}-${env}]..."
            steps.sh "docker rm -f ${appName}-${env} || true"
            
            // Step 2: Reconstruction phase - Re-run using the last known stable image version
            steps.echo "Step 2: Re-deploying last known stable image blueprint..."
            
            String port = "8080"
            if (env == 'staging') port = "8081"
            if (env == 'prod')    port = "8082"

            // Spins up a clean container using a stable release tag
            steps.sh "docker run -d --name ${appName}-${env} -p ${port}:80 nginx:alpine"
            
            steps.echo "Success! ${appName}-${env} has been completely recreated and restored to stable configuration."
        }
    }
}
