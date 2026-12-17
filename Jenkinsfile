pipeline {
    agent any

    parameters {
        choice(
            name: 'ENVIRONMENT',
            choices: ['dev', 'test'],
            description: 'Конфигурация для запуска приложения'
        )
    }

    stages {
        stage('Checkout') {
            steps {
                checkout scm
            }
        }
        stage('Build') {
            steps {
                sh 'mvn compile'
            }
        }
        stage('Static Analysis') {
            steps {
                sh 'mvn checkstyle:check'
            }
        }
        stage('Test') {
            steps {
                sh 'mvn test'
            }
        }
        stage('Package') {
            steps {
                sh 'mvn package -DskipTests'
            }
        }

        stage('Configuration Check') {
            steps {
                withCredentials([
                    string(
                        credentialsId: 'lab7-enrollment-token',
                        variable: 'ENROLLMENT_ADMIN_TOKEN'
                    )
                ]) {
                    sh '''
                        set +x

                        case "${ENVIRONMENT:-}" in
                            dev|test) ;;
                            *) echo "Выберите окружение dev или test"; exit 1 ;;
                        esac

                        if [ -z "${ENROLLMENT_ADMIN_TOKEN:-}" ]; then
                            echo "Jenkins не передал ключ для административной отмены"
                            exit 1
                        fi

                        java "-Dapp.config=config/${ENVIRONMENT}.properties" \
                            -jar target/proj2-1.0-SNAPSHOT.jar --demo
                    '''
                }
            }
        }

        stage('Publish JUnit Report') {
            steps {
                junit 'target/surefire-reports/*.xml'
            }
        }
    }
}