// Chaine CI/CD : GitHub -> tests -> SonarQube -> images Docker -> Docker Hub -> Kubernetes
// Identifiants a creer dans Jenkins : sonar-token (texte secret), dockerhub (utilisateur + jeton),
// kubeconfig (fichier secret cree par infra/k8s/setup_k8s.sh), smtp (adresse Gmail + mot de passe d'application)
pipeline {
    agent any

    tools {
        jdk 'jdk21'
        maven 'maven3'
    }

    options {
        timestamps()
        disableConcurrentBuilds()
        timeout(time: 60, unit: 'MINUTES')
        buildDiscarder(logRotator(numToKeepStr: '15', artifactNumToKeepStr: '5'))
        skipDefaultCheckout()
    }

    environment {
        IMAGE = 'azizjouini05/jouiniaziz_4actuariat'
        // Une branche d'essai a son propre projet Sonar, pour ne pas melanger ses resultats avec main
        SONAR_KEY = "${env.BRANCH_NAME == 'main' ? '4Actuariat_jouini' : '4Actuariat_jouini_essai'}"
    }

    stages {
        stage('Checkout') {
            steps {
                checkout scm
                sh 'git log -1 --oneline'
            }
        }

        stage('Build') {
            steps {
                dir('backend') { sh 'mvn -B -ntp clean compile' }
            }
        }

        stage('Tests + JaCoCo') {
            steps {
                dir('backend') { sh 'mvn -B -ntp test' }
            }
            post {
                always {
                    junit 'backend/target/surefire-reports/*.xml'
                    recordCoverage tools: [[parser: 'JACOCO', pattern: 'backend/target/site/jacoco/jacoco.xml']],
                                   sourceDirectories: [[path: 'backend/src/main/java']]
                }
            }
        }

        stage('Frontend') {
            steps {
                script {
                    docker.image('node:24.24.0-alpine').inside('-e HOME=/tmp -e CI=true') {
                        dir('frontend') {
                            sh 'npm ci --no-audit --no-fund'
                            sh 'npm test -- --watch=false'
                            sh 'npm run build'
                        }
                    }
                }
            }
        }

        stage('SonarQube') {
            steps {
                dir('backend') {
                    withSonarQubeEnv('sonarqube') {
                        sh 'mvn -B -ntp org.sonarsource.scanner.maven:sonar-maven-plugin:5.9.0.7382:sonar -Dsonar.projectKey=$SONAR_KEY -Dsonar.projectName=$SONAR_KEY'
                    }
                }
            }
        }

        stage('Quality Gate') {
            steps {
                // SonarQube previent Jenkins par un webhook ; en cas d'echec, le pipeline s'arrete ici
                timeout(time: 10, unit: 'MINUTES') {
                    waitForQualityGate abortPipeline: true
                }
            }
        }

        stage('Package') {
            steps {
                dir('backend') { sh 'mvn -B -ntp package -DskipTests' }
                archiveArtifacts artifacts: 'backend/target/*.jar', fingerprint: true
            }
        }

        stage('Images Docker') {
            when { branch 'main' }
            steps {
                sh '''
                    docker build -t ${IMAGE}_backend:$BUILD_NUMBER -t ${IMAGE}_backend:latest backend
                    docker build -t ${IMAGE}_frontend:$BUILD_NUMBER -t ${IMAGE}_frontend:latest frontend
                '''
            }
        }

        stage('Docker Hub') {
            when { branch 'main' }
            environment {
                // Connexion gardee dans un dossier temporaire, supprime a la fin
                DOCKER_CONFIG = "${env.WORKSPACE_TMP}/docker"
            }
            steps {
                withCredentials([usernamePassword(credentialsId: 'dockerhub', usernameVariable: 'DOCKER_USER', passwordVariable: 'DOCKER_TOKEN')]) {
                    sh '''
                        mkdir -p "$DOCKER_CONFIG"
                        echo "$DOCKER_TOKEN" | docker login -u "$DOCKER_USER" --password-stdin
                        for part in backend frontend; do
                            docker push ${IMAGE}_$part:$BUILD_NUMBER
                            docker push ${IMAGE}_$part:latest
                        done
                    '''
                }
            }
            post {
                always { sh 'docker logout || true; rm -rf "$DOCKER_CONFIG"' }
            }
        }

        stage('Deploy Kubernetes') {
            when { branch 'main' }
            steps {
                withCredentials([file(credentialsId: 'kubeconfig', variable: 'KUBECONFIG')]) {
                    // Chaque build deploie ses propres images : le numero du build remplace latest
                    sh '''
                        for app in mysql spring frontend; do
                            sed "s|\\(image: ${IMAGE}_[a-z]*\\):latest|\\1:$BUILD_NUMBER|" k8s/$app-deployment.yaml | kubectl apply -f -
                        done
                        kubectl rollout status deployment/mysql --timeout=600s
                        kubectl rollout status deployment/spring --timeout=900s
                        kubectl rollout status deployment/frontend --timeout=120s
                    '''
                }
            }
            post {
                always {
                    withCredentials([file(credentialsId: 'kubeconfig', variable: 'KUBECONFIG')]) {
                        sh 'kubectl get deployments,pods -o wide'
                    }
                }
            }
        }
    }

    // Un email a la fin de chaque pipeline. L'adresse vient de l'identifiant smtp : elle n'est pas dans le depot.
    post {
        always {
            withCredentials([usernamePassword(credentialsId: 'smtp', usernameVariable: 'MAIL', passwordVariable: 'MAIL_PASSWORD')]) {
                emailext(
                    from: env.MAIL,
                    to: env.MAIL,
                    subject: "${currentBuild.currentResult} : ${env.JOB_NAME} #${env.BUILD_NUMBER}",
                    body: "Resultat : ${currentBuild.currentResult}\nBranche : ${env.BRANCH_NAME}\nDuree : ${currentBuild.durationString}\nDetails : ${env.BUILD_URL}"
                )
            }
        }
    }
}
