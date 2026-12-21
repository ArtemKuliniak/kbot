pipeline {
    agent { label 'built-in' }

    environment {
        REPO   = 'https://github.com/ArtemKuliniak/kbot.git'
        BRANCH = 'develop'
    }

    parameters {
        choice(name: 'OS', choices: ['linux', 'darwin', 'windows', 'all'],
               description: 'Target OS (all = linux, darwin, windows)')
        choice(name: 'ARCH', choices: ['amd64', 'arm64'],
               description: 'Target architecture')
        booleanParam(name: 'RUN_TESTS', defaultValue: true,
               description: 'Run format check, lint and tests')
        booleanParam(name: 'BUILD_IMAGE', defaultValue: false,
               description: 'Build Docker image (linux/windows targets only)')
    }

    stages {
        stage('Info') {
            steps {
                echo "Build for platform: ${params.OS}"
                echo "Build for arch: ${params.ARCH}"
                echo "Run tests: ${params.RUN_TESTS}"
                echo "Build image: ${params.BUILD_IMAGE}"
            }
        }

        stage('Clone') {
            steps {
                echo 'CLONE REPOSITORY'
                git branch: "${BRANCH}", url: "${REPO}"
            }
        }

        stage('Test') {
            when { expression { params.RUN_TESTS } }
            steps {
                echo 'TEST EXECUTION STARTED'
                sh 'make lint'
                sh 'make test'
            }
        }

        stage('Build') {
            steps {
                echo 'BUILD EXECUTION STARTED'
                script {
                    def targets = (params.OS == 'all') ? ['linux', 'darwin', 'windows'] : [params.OS]
                    targets.each { os ->
                        sh "make build TARGETOS=${os} TARGETARCH=${params.ARCH}"
                        // keep each platform's binary under a distinct name
                        sh "mv kbot${os == 'windows' ? '.exe' : ''} kbot-${os}-${params.ARCH}${os == 'windows' ? '.exe' : ''}"
                    }
                }
                archiveArtifacts artifacts: 'kbot-*', fingerprint: true
            }
        }

        stage('Image') {
            when { expression { params.BUILD_IMAGE && params.OS != 'all' && params.OS != 'darwin' } }
            steps {
                echo 'IMAGE BUILD STARTED'
                sh "make image TARGETOS=${params.OS} TARGETARCH=${params.ARCH}"
            }
        }
    }

    post {
        always {
            sh 'make clean || true'
        }
    }
}
