// Jenkinsfile — BlogForge CI/CD Pipeline
// Scripted pipeline: build → test → docker → helm deploy on Kind

// ─── Configuration ────────────────────────────────────────────────────
def DOCKER_REGISTRY  = 'blogforge'
def HELM_CHART       = 'helm/blogforge'
def HELM_RELEASE     = 'blogforge'
def K8S_NAMESPACE    = 'blogforge'
def SLACK_CHANNEL    = '#blogforge-deploys'

def SERVICES = ['user-service', 'post-service']

// ─── Helpers ──────────────────────────────────────────────────────────
def getImageTag() {
    def version = sh(
        script: "mvn help:evaluate -Dexpression=project.version -q -DforceStdout",
        returnStdout: true
    ).trim()
    def sha = env.GIT_COMMIT?.take(8) ?: 'local'
    return "${version}-${sha}"
}

def isDeployBranch() {
    return env.GIT_BRANCH in ['origin/main', 'origin/develop']
}

def getEnvironment() {
    return env.GIT_BRANCH == 'origin/main' ? 'prod' : 'dev'
}

// ═════════════════════════════════════════════════════════════════════
// PIPELINE
// ═════════════════════════════════════════════════════════════════════
node('jenkins-agent') {

    def imageTag = ''
    def deployEnv = ''

    timestamps {
        ansiColor('xterm') {
            try {

                // ── Stage 1: Checkout ──────────────────────────────────
                stage('Checkout') {
                    checkout scm
                    sh 'git fetch --tags'
                    imageTag  = getImageTag()
                    deployEnv = getEnvironment()
                    currentBuild.displayName = "#${BUILD_NUMBER} | ${imageTag}"
                    echo "Tag: ${imageTag} | Env: ${deployEnv} | Deploy: ${isDeployBranch()}"
                }

                // ── Stage 2: Build & Test ──────────────────────────────
                stage('Build & Test') {
                    // Run Maven inside its own Docker container —
                    // no Maven install needed on the Jenkins agent itself.
                    sh """
                        docker run --rm \
                          -v \$(pwd):/workspace \
                          -v \$HOME/.m2:/root/.m2 \
                          -w /workspace \
                          maven:3.9.6-eclipse-temurin-17 \
                          mvn clean verify -B -T 4 --no-transfer-progress
                    """
                    junit allowEmptyResults: true,
                          testResults: '**/target/surefire-reports/*.xml'
                }

                // ── Stage 3: Docker Build (parallel per service) ───────
                stage('Docker Build') {
                    def builds = [:]
                    SERVICES.each { svc ->
                        def s = svc    // capture variable for closure
                        builds["Build ${s}"] = {
                            sh """
                                DOCKER_BUILDKIT=1 docker build \
                                  --target runtime \
                                  -t ${DOCKER_REGISTRY}/${s}:${imageTag} \
                                  -t ${DOCKER_REGISTRY}/${s}:latest \
                                  -f ${s}/Dockerfile .
                            """
                            echo "Built ${s}:${imageTag}"
                        }
                    }
                    parallel builds
                }

                // ── Stage 4: Terraform (provision Kind cluster) ────────
                if (isDeployBranch()) {
                    stage('Terraform') {
                        dir('terraform') {
                            sh 'terraform init -input=false'
                            sh '''
                                terraform plan \
                                  -var="app_version=''' + imageTag + '''" \
                                  -input=false \
                                  -out=tfplan
                            '''
                            sh 'terraform apply -input=false -auto-approve tfplan'

                            // Capture kubeconfig for subsequent stages
                            env.KUBECONFIG = sh(
                                script: 'terraform output -raw kubeconfig_path',
                                returnStdout: true
                            ).trim()
                        }
                    }

                    // ── Stage 5: Load images into Kind ─────────────────
                    stage('Load Images → Kind') {
                        SERVICES.each { svc ->
                            sh "kind load docker-image ${DOCKER_REGISTRY}/${svc}:${imageTag} --name blogforge"
                        }
                    }

                    // ── Stage 6: Helm Deploy ───────────────────────────
                    stage("Helm Deploy → ${deployEnv}") {
                        def valuesFlag = deployEnv == 'prod'
                            ? "-f ${HELM_CHART}/values.yaml -f ${HELM_CHART}/values-prod.yaml"
                            : "-f ${HELM_CHART}/values.yaml"

                        sh """
                            helm upgrade --install ${HELM_RELEASE} ${HELM_CHART} \
                              --namespace ${K8S_NAMESPACE} \
                              --create-namespace \
                              ${valuesFlag} \
                              --set userService.image.tag=${imageTag} \
                              --set postService.image.tag=${imageTag} \
                              --atomic \
                              --timeout 10m \
                              --history-max 5
                        """
                    }

                    // ── Stage 7: Verify rollout ────────────────────────
                    stage('Verify Rollout') {
                        sh """
                            kubectl rollout status deployment/user-service \
                              -n ${K8S_NAMESPACE} --timeout=5m
                            kubectl rollout status deployment/post-service \
                              -n ${K8S_NAMESPACE} --timeout=5m
                        """
                        echo "All deployments healthy ✓"
                    }

                    // ── Stage 8: Smoke Test ────────────────────────────
                    stage('Smoke Test') {
                        // Port-forward in background, test, then kill
                        sh """
                            kubectl port-forward svc/user-service-svc 18080:8080 \
                              -n ${K8S_NAMESPACE} &
                            PF_PID=\$!
                            sleep 5
                            curl -sf http://localhost:18080/actuator/health | grep UP
                            kill \$PF_PID || true
                        """
                        echo "Smoke tests passed ✓"
                    }
                }

                // ── Success ────────────────────────────────────────────
                echo "✅ Pipeline SUCCESS — ${imageTag} deployed to ${deployEnv}"

            } catch (err) {

                // ── Auto rollback on deploy failure ───────────────────
                if (isDeployBranch()) {
                    echo "Rolling back Helm release..."
                    sh "helm rollback ${HELM_RELEASE} -n ${K8S_NAMESPACE} || true"
                }

                currentBuild.result = 'FAILURE'
                echo "❌ Pipeline FAILED: ${err.getMessage()}"
                throw err

            } finally {

                // Always clean up local Docker images from agent
                SERVICES.each { svc ->
                    sh "docker rmi ${DOCKER_REGISTRY}/${svc}:${imageTag} || true"
                }
                sh "docker system prune -f || true"

                // Archive test results regardless of outcome
                archiveArtifacts artifacts: '**/target/surefire-reports/**',
                                 allowEmptyArchive: true
            }

        } // ansiColor
    } // timestamps
} // node
