FROM node:22-bookworm-slim AS node-runtime

FROM docker:cli AS docker-runtime

FROM jenkins/inbound-agent:jdk21

USER root

# Install build dependencies
RUN apt-get update \
    && apt-get install -y --no-install-recommends \
        git \
        maven \
        curl \
        jq \
        ca-certificates \
        bash \
        unzip \
    && rm -rf /var/lib/apt/lists/*

# Install Node.js and npm
COPY --from=node-runtime /usr/local/bin/node /usr/local/bin/node
COPY --from=node-runtime /usr/local/lib/node_modules /usr/local/lib/node_modules

RUN ln -sf /usr/local/lib/node_modules/npm/bin/npm-cli.js /usr/local/bin/npm \
    && ln -sf /usr/local/lib/node_modules/npm/bin/npx-cli.js /usr/local/bin/npx

# Install Docker CLI and Compose plugin
COPY --from=docker-runtime /usr/local/bin/docker /usr/local/bin/docker
COPY --from=docker-runtime /usr/local/libexec/docker/cli-plugins/ /usr/local/libexec/docker/cli-plugins/

# Prepare agent workspace
RUN mkdir -p /home/jenkins/agent \
    && chown -R jenkins:jenkins /home/jenkins

USER jenkins

WORKDIR /home/jenkins/agent