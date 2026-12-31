pipeline {
    agent any

    stages {
        stage('Checkout') {
            steps {
                checkout scm
            }
        }

        stage('Cucumber Dry-Run') {
            steps {
                bat 'mvn test -Dcucumber.execution.dry-run=true'
            }
        }

        stage('Run Automated Tests') {
            steps {
                bat 'mvn test -Dheadless=true'
            }
        }
    }

    post {
        always {
            junit allowEmptyResults: true, testResults: 'target/surefire-reports/*.xml'
            archiveArtifacts artifacts: 'target/cucumber.html', allowEmptyArchive: true
        }
    }
}
