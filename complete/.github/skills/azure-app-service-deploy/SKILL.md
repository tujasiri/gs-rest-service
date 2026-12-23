---
name: azure-app-service-deploy
description: Deploy this Maven Spring Boot application to the Azure App Service configured in pom.xml using GitHub Actions and Azure secrets.
---

# Deploy to Azure App Service

Use this skill when asked to configure or run a GitHub Actions deployment of this project to Azure App Service. Read `pom.xml` first; it is the source of truth for the target and plugin configuration. Currently it names app `gs-rest-service-api-westus`, resource group `DefaultResourceGroup-USW3`, region `westus3`, Linux/Java 17/Java SE, and `azure-webapp-maven-plugin` 2.14.1. The POM does not specify a subscription. Confirm the intended target and subscription before deploying; this changes a live service.

## Prerequisites

- Use an existing GitHub Actions workflow if available; otherwise create one under `.github/workflows/`. Do not add a deployment trigger or run a deployment without authorization. A manual `workflow_dispatch` trigger is a safe starting point.
- Prefer Azure OIDC over a long-lived client secret. Configure a Microsoft Entra application or managed identity with a federated credential matching the repository and the workflow's branch or GitHub environment, and grant it the Azure permissions needed to deploy to the target app. The subscription must contain the configured resource group and app.
- Make the identity's client ID, tenant ID, and subscription ID available as GitHub Actions secrets. The example names `AZURE_CLIENT_ID`, `AZURE_TENANT_ID`, and `AZURE_SUBSCRIPTION_ID` are conventions, not names verified in this repository; map to the existing secret names if different. Use a protected GitHub environment when appropriate, and make its name match the federated credential subject.
- GitHub secrets are available only to authorized workflow runs, not to an agent's local shell. Never print or commit secret values, enable shell tracing around credentials, or expose deployment secrets to untrusted pull requests. If access or setup is missing, report the blocker instead of inventing credentials.

## Workflow pattern

Adapt this job to an authorized workflow. Set `environment:` if using environment-scoped secrets or approvals. `id-token: write` is required for OIDC; the Azure Maven plugin uses the Azure CLI login established in the same job.

```yaml
name: Deploy Azure App Service
on:
  workflow_dispatch:
permissions:
  contents: read
  id-token: write
jobs:
  deploy:
    runs-on: ubuntu-latest
    steps:
      - uses: actions/checkout@v4
      - uses: actions/setup-java@v4
        with:
          distribution: temurin
          java-version: '17'
          cache: maven
      - name: Build and test
        run: |
          chmod +x ./mvnw
          ./mvnw -B clean verify
      - uses: azure/login@v2
        with:
          client-id: ${{ secrets.AZURE_CLIENT_ID }}
          tenant-id: ${{ secrets.AZURE_TENANT_ID }}
          subscription-id: ${{ secrets.AZURE_SUBSCRIPTION_ID }}
      - name: Deploy using pom.xml
        run: ./mvnw -B azure-webapp:deploy
      - name: Check deployed date endpoint
        shell: bash
        run: |
          host=$(az webapp show --resource-group DefaultResourceGroup-USW3 --name gs-rest-service-api-westus --query defaultHostName -o tsv)
          test -n "$host"
          curl --fail --silent --show-error --retry 6 --retry-delay 10 --retry-connrefused "https://$host/date" | python3 -c 'import json, sys; from datetime import date; date.fromisoformat(json.load(sys.stdin)["date"])'
```

Keep the health-check app and resource-group arguments synchronized with `pom.xml`. `clean verify` runs the JUnit tests and removes stale JARs before packaging; the plugin deploys files matching `target/*.jar`. Do not replace this with an unclean build or skip tests without explicit authorization. The `/date` check verifies that the endpoint returns an ISO date, not that the service is otherwise healthy.

## Execute and troubleshoot

1. Verify the workflow, secret names, identity, target, and any environment approvals; do not display secret values. Commit and push workflow changes only if requested.
2. Trigger the authorized workflow from the appropriate trusted ref, then inspect its run status and logs. Report the workflow URL, target, build/deploy result, and endpoint check. If GitHub access or secrets are unavailable, leave the workflow ready and clearly state what remains.
3. For login failures, check the federated credential issuer/subject/audience, secret mappings, `id-token` permission, and environment protection. For authorization or target failures, check the subscription, role assignments, app name, and resource group. For deployment failures, inspect the plugin output and App Service logs without revealing credentials. Do not silently create or retarget Azure resources.

