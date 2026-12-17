pipeline {
    agent any

    environment {
        DEPLOY_DIR = '/var/jenkins_home/deploy/proj2-lab8'
    }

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
                sh 'mvn clean compile'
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

        stage('Deploy') {
            steps {
                sh '''
                    set -eu

                    archive=target/proj2-1.0-SNAPSHOT.jar
                    test -s "$archive"
                    test -r config/dev.properties
                    test -r config/test.properties

                    mkdir -p "$DEPLOY_DIR/config" "$DEPLOY_DIR/backup"

                    if [ -f "$DEPLOY_DIR/application.jar" ]; then
                        cp "$DEPLOY_DIR/application.jar" "$DEPLOY_DIR/backup/previous-application.jar"
                    fi

                    cp "$archive" "$DEPLOY_DIR/application.jar"
                    cp config/dev.properties config/test.properties "$DEPLOY_DIR/config/"

                    cmp "$archive" "$DEPLOY_DIR/application.jar"
                    cmp config/dev.properties "$DEPLOY_DIR/config/dev.properties"
                    cmp config/test.properties "$DEPLOY_DIR/config/test.properties"
                    echo "JAR и обе конфигурации скопированы в $DEPLOY_DIR"
                '''
            }
        }

        stage('Run and Verify') {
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

                        java "-Dapp.config=$DEPLOY_DIR/config/${ENVIRONMENT}.properties" \
                            -jar "$DEPLOY_DIR/application.jar" --demo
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