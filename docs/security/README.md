
# Security Review

Review date: December 13, 2026

## 1. Scope

SmartInvest Compass is a production-oriented, locally deployable
investment decision assistant MVP built for the SmartInvest
internship assignment.

The application uses fictional investment opportunity data.
It is intended for local demonstration and evaluation, not
public production deployment or execution of financial transactions.

This review covers:

- Application security controls
- Dependency vulnerability findings
- Secret management
- Git history scanning
- HTTP security headers
- Container runtime security
- Actuator endpoint restrictions
- CI supply-chain security
- Known limitations and future improvements

## 2. Implemented Security Controls

### Application Security

- Backend request validation.
- Financial input and output guardrails.
- Prompt injection detection for supported attack patterns.
- Financial disclaimers in AI responses.
- Deterministic financial calculations in Java.
- PostgreSQL as the authoritative investment data source.
- Sanitized Markdown rendering using DOMPurify.
- Raw HTML disabled in Markdown rendering.
- Restricted Spring Boot default error response information.
- Sanitized AI provider failure logging.

Financial guardrails reduce risk but do not guarantee that every
possible unsafe or misleading AI response will be detected.

### Secret Management

- Credentials are provided through environment variables.
- The Gemini API key is supplied only to the backend.
- Real environment files are excluded from Git.
- Environment files and common credential files are excluded
  from Docker build contexts.
- The repository contains a placeholder environment template.
- The local development .env file has permissions set to 600.
- Standard CI regression tests do not require a Gemini API key.

Runtime environment variables remain accessible to sufficiently
privileged Docker users. A production deployment should use
managed secret storage.

### HTTP Security

Nginx applies the following response headers:

| Header | Policy |
|---|---|
| X-Content-Type-Options | nosniff |
| X-Frame-Options | DENY |
| Referrer-Policy | no-referrer |
| Permissions-Policy | Camera, microphone and geolocation disabled |
| Content-Security-Policy | Restricted to approved resource sources |

The Content Security Policy restricts scripts and network
connections to the same origin, prohibits object embedding
and framing, and permits inline styles for frontend compatibility.

Nginx version disclosure is disabled.

HTTPS and HSTS are not configured because the current deployment
is intended for localhost demonstration.

### Container Security

- Multi-stage backend and frontend Docker builds.
- Java backend runs as a non-root user (UID/GID 10001).
- All Linux capabilities are dropped from the backend container.
- no-new-privileges is enabled for the backend and frontend.
- The backend has no directly published host port.
- Frontend and PostgreSQL published ports are bound to localhost.
- PostgreSQL data is persisted using a named volume.
- Docker health checks establish initial service readiness.

### Actuator Security

Spring Boot web endpoint exposure is explicitly restricted to
health. JMX endpoint exposure is disabled.

Health component information and details are hidden.

Nginx also restricts Actuator forwarding to the exact health
endpoint, providing an additional layer of protection.

### CI Supply-Chain Security

- GitHub Actions references are pinned to full commit SHAs.
- Workflow token permissions are restricted to contents: read.
- Checkout credentials are not persisted.
- Java and Node.js release lines are explicitly configured.
- Maven Wrapper and npm lockfile provide dependency controls.
- Live Gemini tests are excluded from the standard CI workflow.

Pinned actions require periodic review and security updates.

## 3. Dependency Vulnerability Audit

Audit date: December 13, 2026

Commands executed:

    npm audit
    npm audit --omit=dev
    npm explain glob
    npm audit fix --dry-run

### Results

| Audit scope | Result |
|---|---|
| Complete npm dependency tree | 5 moderate findings |
| Production npm dependency tree | 0 reported vulnerabilities |

The reported findings involve development dependencies reached
through Vue Test Utils, js-beautify, glob, editorconfig and
minimatch.

### Identified Advisories

| Package | Advisory |
|---|---|
| glob | GHSA-qxr8-q827-836c |
| glob | GHSA-c6wh-w8c3-cv3g |
| minimatch | GHSA-g3hv-75wg-m249 |
| minimatch | GHSA-c859-jr93-m5j4 |

Advisory references:

- https://github.com/advisories/GHSA-qxr8-q827-836c
- https://github.com/advisories/GHSA-c6wh-w8c3-cv3g
- https://github.com/advisories/GHSA-g3hv-75wg-m249
- https://github.com/advisories/GHSA-c859-jr93-m5j4

### Remediation Decision

The npm audit suggested a forced downgrade of Vue Test Utils
from version 2.6.0 to version 2.4.11.

The forced dependency change was not applied because it was
classified as a breaking change, no compatible automatic
remediation was identified by the audit, and the current
frontend regression suite passed.

The findings are accepted temporarily for the local assignment
MVP and should be reviewed when compatible fixes are available.

The production frontend container serves compiled static files
through Nginx and does not contain the Node.js testing environment.
Nevertheless, development dependency vulnerabilities remain
relevant to build and CI security.

Zero production npm audit findings do not establish that the
application or its container images are vulnerability-free.

## 4. Secret Scanning Results

Tool: Gitleaks 8.30.1

Command:

    gitleaks git --redact=100 .

Results:

| Metric | Result |
|---|---|
| Commits scanned | 35 |
| Data scanned | Approximately 690 KB |
| Detected secrets | 0 |
| Redaction | Enabled |

The scan reported no leaks in the Git history examined.

The local environment file was also confirmed to be ignored,
untracked and restricted to permissions 600.

These results are point-in-time findings and do not guarantee
the absence of all possible secret exposure.

## 5. Regression Verification

### Backend

Command:

    RUN_GEMINI_SMOKE_TEST=false \
    RUN_AI_EVALUATION=false \
    ./mvnw --batch-mode --no-transfer-progress clean verify

| Metric | Result |
|---|---|
| Tests discovered | 151 |
| Passed | 144 |
| Failures | 0 |
| Errors | 0 |
| Skipped | 7 |
| Build | Successful |

The seven skipped tests are opt-in live Gemini and AI evaluation
tests. Standard regression testing does not consume model quota.

### Frontend

Commands:

    npm run test:unit -- --run
    npm run build

| Metric | Result |
|---|---|
| Test files passed | 5 |
| Tests passed | 40 |
| Type checking | Successful |
| Production build | Successful |

Total deterministic regression tests passed: 184.

## 6. Deployment Security Verification

The hardened backend and frontend images were rebuilt successfully.

All three Docker Compose services became healthy.

### HTTP and Nginx

- All five configured browser security headers were observed.
- Nginx version disclosure was suppressed.
- Nginx configuration syntax validation passed.

### Actuator

| Endpoint | Nginx | Spring Boot |
|---|---|---|
| /actuator/health | 200 | 200 |
| /actuator/env | 404 | 404 |
| /actuator/beans | 404 | 404 |
| /actuator/configprops | 404 | 404 |
| /actuator/metrics | 404 | 404 |

All ten endpoint status checks passed.

The health response reported status UP and health group names
without exposing internal component details.

### Container Privileges

Observed backend runtime configuration:

    uid=10001(app)
    gid=10001(app)
    CapEff: 0000000000000000
    CapBnd: 0000000000000000
    NoNewPrivs: 1

Docker inspection confirmed all backend Linux capabilities
were dropped and no-new-privileges was enabled.

Frontend inspection confirmed no-new-privileges was enabled.

### Verification Boundaries

HTTP header presence and runtime privilege settings were verified.

Complete manual browser compatibility testing is a separate
final verification activity.

Dedicated Java dependency and container image vulnerability
scans have not been completed as part of this review.

## 7. Known Limitations and Residual Risks

| Limitation | Future Improvement |
|---|---|
| No user authentication | Secure authentication and session management |
| No conversation ownership enforcement | Per-user resource authorization |
| No production request rate limiting | User quotas and API throttling |
| HTTP-only localhost deployment | HTTPS, HSTS and secure ingress |
| Runtime environment variables for secrets | Managed secret storage and rotation |
| Mutable Docker base image tags | Reviewed digest pinning and automated updates |
| Moderate development dependency findings | Compatible dependency remediation |
| Limited AI guardrail coverage | Expanded adversarial and semantic evaluation |
| External AI provider dependency | Timeouts, quotas and resilience improvements |
| Investor data sent to Gemini | Privacy controls and data minimization |
| No completed Java and image vulnerability scan | Continuous vulnerability scanning |
| No established regulatory compliance | Appropriate legal and compliance review |

Conversation identifiers are not authentication credentials.
Anyone able to access the unauthenticated conversation API
may access or modify conversation data.

Localhost binding reduces network exposure but does not
provide authentication or user isolation.

## 8. Production Deployment Boundary

SmartInvest Compass should not be exposed directly to the public
internet in its current form.

The application does not execute investment transactions,
guarantee financial returns, or claim regulatory approval.

Public deployment would require authentication, authorization,
TLS, secret management, rate limiting, privacy controls,
continuous security monitoring and additional security testing.

The implemented security controls provide defense in depth
for a local demonstration MVP, not a guarantee of complete
application security.
