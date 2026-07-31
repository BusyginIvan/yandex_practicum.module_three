# Banking Platform

A Spring Boot-based microservices banking application.

The project is deployed to Kubernetes using Helm.
Application configuration is stored in Helm charts and injected into containers through `ConfigMap` and `Secret` resources.

## System Components

* `bank-ui` — user-facing web interface
* `gateway` — single entry point for internal APIs
* `accounts` — user profile and account balance
* `cash` — cash deposits and withdrawals
* `transfers` — money transfers
* `notifications` — operation notification logging
* `keycloak` — authentication and authorization
* `postgres` — shared database
* `kafka` — message broker
* `zipkin` — distributed trace visualization
* `prometheus` — metrics collection
* `grafana` — metrics dashboards and alerts
* `elasticsearch` — log storage
* `logstash` — log ingestion and delivery to Elasticsearch
* `kibana` — log visualization

## Technologies

* Java 21
* Maven Wrapper
* Spring Boot 3
* Spring Cloud Gateway
* Spring Security + OAuth 2.0 / OIDC
* Keycloak
* Spring MVC / Thymeleaf
* Spring Data JPA / Hibernate
* Spring Kafka
* Micrometer / Spring Boot Actuator
* Zipkin
* Prometheus
* Grafana
* Elasticsearch / Logstash / Kibana
* PostgreSQL
* Helm
* Kubernetes
* Docker Desktop
* Testcontainers
* Spring Cloud Contract
* JUnit 5 / MockMvc / Mockito

## Architecture

### Kubernetes

* one namespace: `banking-platform`
* one umbrella chart: `helm/`
* child charts:

  * `postgres`
  * `keycloak`
  * `kafka`
  * `zipkin`
  * `elasticsearch`
  * `logstash`
  * `kibana`
  * `prometheus`
  * `grafana`
  * `apps` for `bank-ui`, `gateway`, `accounts`, `cash`, `transfers`, and `notifications`
* `postgres` is deployed as a `StatefulSet`
* the following services are exposed externally through `NodePort`:

  * `bank-ui`
  * `keycloak`
  * `zipkin`
  * `kibana`
  * `grafana`

### Configuration

* shared configuration for Spring applications: [helm/application.yml](helm/application.yml)
* shared application logging configuration: [helm/logback-spring.xml](helm/logback-spring.xml)
* application-specific configuration files: `helm/charts/apps/configs/*.yml`
* the shared `ConfigMap` is created in the umbrella chart
* service-specific `ConfigMap` resources are created in the `apps` chart
* secrets are defined in `helm/values.secrets.yaml`

### Database

The project uses a single PostgreSQL database named `bank`, divided into schemas:

* `accounts`
* `cash`
* `transfers`
* `notifications`

### Notifications

* `accounts`, `cash`, and `transfers` publish events to Kafka
* three topics are used for notifications:

  * `notifications.cash`
  * `notifications.profile`
  * `notifications.transfer`
* `notifications` consumes events from Kafka using `@KafkaListener` and logs them instead of sending real notifications

### Kafka

* in the local environment, Kafka is deployed as a single-node broker
* the `notifications.cash`, `notifications.profile`, and `notifications.transfer` topics are created automatically during deployment
* if Kafka configuration related to storage or internal broker topics changes, the local environment may require a complete recreation of the namespace and PVCs using `task clean`

### Observability

* HTTP, JDBC, and Kafka traces are sent to `Zipkin`
* all applications expose metrics to `Prometheus` through `/actuator/prometheus`
* Grafana datasources, dashboards, and alert rules are provisioned automatically
* applications send structured JSON logs to `Logstash`
* `Logstash` forwards logs to `Elasticsearch`
* logs can be viewed in `Kibana`

## Requirements

* Docker Desktop
* Kubernetes enabled in Docker Desktop
* `helm`
* `task` (optional)

Use Docker Desktop Kubernetes with `provisioner = kubeadm`. With `kind`, NodePort access through `localhost:30080` and `localhost:30081` may not work.

## Tool Installation

### Docker Desktop

Install Docker Desktop:
https://www.docker.com/products/docker-desktop/

In Docker Desktop settings:

1. open `Settings -> Kubernetes`
2. enable `Enable Kubernetes`
3. select **`kubeadm`**
4. wait for the cluster to start

Verify the installation:

```bash
kubectl get nodes
```

### Helm

If `helm` is not installed, install it using any suitable method.

**Windows:**

```bash
winget install Helm.Helm
```

**macOS:**

```bash
brew install helm
```

**Linux:**

```bash
sudo snap install helm --classic
```

If none of these options is suitable, install `helm` using the official instructions:
https://helm.sh/docs/intro/install/

Verify the installation:

```bash
helm version
```

### Task

`Task` is required to run commands from `Taskfile.yml`.

**Windows:**

```bash
winget install Task.Task
```

**macOS:**

```bash
brew install go-task/tap/go-task
```

**Linux:**

```bash
sudo snap install task --classic
```

If none of these options is suitable, install `Task` using the official instructions:
https://taskfile.dev/docs/installation

Verify the installation:

```bash
task --version
```

## Secret Configuration

Create the following local file:

```text
helm/values.secrets.yaml
```

You can create it by copying and renaming the [helm/values.secrets.example.yaml](helm/values.secrets.example.yaml) template.

The template already contains a valid structure and example values for local development.

## First Run

Before the first run, change the following value in [helm/application.yml](helm/application.yml):

* `postgres.sql.init.mode: never` -> `postgres.sql.init.mode: always`

This allows the applications to initialize the PostgreSQL schemas and data.

## Running the Project

Run the complete build and deployment cycle:

```bash
task up
```

This command:

1. builds all JAR files
2. builds the Docker images
3. updates the `banking-platform` Helm release

After startup, the services are available at:

* `http://localhost:30080` — `bank-ui`
* `http://localhost:30081` — `keycloak`
* `http://localhost:30082` — `zipkin`
* `http://localhost:30083` — `kibana`
* `http://localhost:30084` — `grafana`

## Monitoring and Logging

### Zipkin

* receives traces from all Spring applications
* uses B3 propagation
* traces:

  * incoming HTTP requests
  * outgoing HTTP requests
  * JDBC queries
  * Kafka producer and listener operations

### Prometheus and Grafana

* `Prometheus` scrapes `/actuator/prometheus` from all applications
* collected metrics include:

  * HTTP metrics (`RPS`, `4xx`, `5xx`, latency)
  * standard JVM and Spring Boot metrics
  * custom business metrics
* Grafana dashboards are loaded automatically from:

  * `helm/charts/grafana/dashboards`
* Grafana alert rules are provisioned automatically

### ELK

* applications send JSON logs directly to `Logstash`
* container `stdout` output is limited to `WARN` and `ERROR`
* `Kibana` is used to view logs stored in `Elasticsearch`

## Main Commands

Build everything:

```bash
task build
```

Deploy the Helm release:

```bash
task deploy
```

Remove the Helm release:

```bash
task uninstall
```

Delete the entire `banking-platform` namespace together with all resources and data:

```bash
task clean
```

Restart all `Deployment` and `StatefulSet` resources in the namespace:

```bash
task restart
```

Rebuild and redeploy everything:

```bash
task up
```

## Tests

### Java Tests

```bash
task test:java
```

The project includes:

* unit tests
* end-to-end and integration tests
* contract tests

Backend end-to-end tests use Testcontainers, so Docker must be available.

### Helm Smoke Tests

After deployment, you can run chart-level smoke tests:

```bash
task test:helm
```

These tests verify:

* `actuator/health` availability for Spring services
* OIDC metadata availability for `keycloak`
* `postgres` readiness using `pg_isready`

### All Tests

```bash
task test
```

## Useful Kubernetes Commands

List pods:

```bash
kubectl get pods -n banking-platform
```

List services:

```bash
kubectl get svc -n banking-platform
```

View pod logs:

```bash
kubectl logs -n banking-platform <pod-name>
```

View deployment logs:

```bash
kubectl logs -n banking-platform deploy/bank-ui
```
