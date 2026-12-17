# Stage 1: Build the application
FROM --platform=linux/amd64 gaianmobius/openjdk-21-mvn-3.9.6 as builder

# Arguments for Nexus credentials, repository details, and application version 
ARG NEXUS_REPO_URL
ARG NEXUS_USERNAME
ARG NEXUS_PASSWORD
ARG SONAR_HOST
ARG SONAR_TOKEN
ARG GROUP_ID
ARG ARTIFACT_ID
ARG VERSION
ARG DEPLOYMENT_PLATFORM

# Prepare environment variables from arguments to avoid showing sensitive data
ENV NEXUS_REPO_URL=${NEXUS_REPO_URL}
ENV NEXUS_USERNAME=${NEXUS_USERNAME}
ENV NEXUS_PASSWORD=${NEXUS_PASSWORD}
ENV GROUP_ID=${GROUP_ID}
ENV ARTIFACT_ID=${ARTIFACT_ID}
ENV VERSION=${VERSION}
ENV DEPLOYMENT_PLATFORM=${DEPLOYMENT_PLATFORM}
ENV SONAR_HOST=${SONAR_HOST}
ENV SONAR_TOKEN=${SONAR_TOKEN}

# Set the working directory in the Docker image
WORKDIR /app

# Copy your application's source code and POM to the Docker image
COPY src ./src
COPY pom.xml .

# Prepare Maven settings.xml with the correct Nexus URL and Central repository (Public repository)
RUN mkdir -p /root/.m2 \
 && echo "<?xml version='1.0' encoding='UTF-8'?> \
<settings xmlns='http://maven.apache.org/SETTINGS/1.0.0' \
      xmlns:xsi='http://www.w3.org/2001/XMLSchema-instance' \
      xsi:schemaLocation='http://maven.apache.org/SETTINGS/1.0.0 \
                          https://maven.apache.org/xsd/settings-1.0.0.xsd'> \
    <servers> \
      <server> \
        <id>nexus</id> \
        <username>${NEXUS_USERNAME}</username> \
        <password>${NEXUS_PASSWORD}</password> \
      </server> \
    </servers> \
    <mirrors> \
        <mirror> \
            <id>nexus</id> \
            <name>nexus</name>\
            <mirrorOf>nexus</mirrorOf> \
            <url>${NEXUS_REPO_URL}</url> \
            <blocked>false</blocked>\
        </mirror> \
    </mirrors> \
</settings>" > /root/.m2/settings.xml

# Conditional build steps based on DEPLOYMENT_PLATFORM
RUN if [ "$DEPLOYMENT_PLATFORM" = "dev" ]; then \
        mvn clean install -DskipTests -f pom.xml; \
    elif [ "$DEPLOYMENT_PLATFORM" = "prod" ]; then \
#        mvn clean install -DskipTests -B verify org.sonarsource.scanner.maven:sonar-maven-plugin:sonar -Dsonar.projectKey=${ARTIFACT_ID} -Dsonar.projectName=${SPRING_APPLICATION_NAME} -Dsonar.host.url=${SONAR_HOST} -Dsonar.login=${SONAR_TOKEN} -Dsonar.qualitygate.wait=true -f pom.xml; \
    mvn clean install -DskipTests -f pom.xml; \
    fi
    
RUN mvn deploy:deploy-file \
    -Durl=${NEXUS_REPO_URL} \
    -DrepositoryId=nexus \
    -DpomFile=pom.xml \
    -Dfile=target/${ARTIFACT_ID}-${VERSION}.jar \
    -DgroupId=${GROUP_ID} \
    -DartifactId=${ARTIFACT_ID} \
    -Dversion=${VERSION} \
    -Dpackaging=jar \
    --settings /root/.m2/settings.xml
    
# Removing the Project data from container
RUN rm -rf /root/.m2/settings.xml
