#!/usr/bin/env bash
set -euo pipefail

KCADM="/opt/keycloak/bin/kcadm.sh"
REALM="${KEYCLOAK_REALM:-DEV}"

echo "Authenticating with Keycloak at ${KEYCLOAK_URL}..."
$KCADM config credentials \
  --server "${KEYCLOAK_URL}" \
  --realm master \
  --user "${KC_BOOTSTRAP_ADMIN_USERNAME}" \
  --password "${KC_BOOTSTRAP_ADMIN_PASSWORD}"

# 1. Create Realm (if it doesn't exist)
if $KCADM get "realms/${REALM}" >/dev/null 2>&1; then
  echo "Realm '${REALM}' already exists."
else
  echo "Creating realm '${REALM}'..."
  $KCADM create realms \
    -s realm="${REALM}" \
    -s enabled=true \
    -s displayName="Appointment System DEV realm" \
    -s registrationEmailAsUsername=true \
    -s loginWithEmailAllowed=true \
    -s duplicateEmailsAllowed=false \
    -s accessTokenLifespan=7200 \
    -s accessTokenLifespanForImplicitFlow=7200 \
    -s ssoSessionIdleTimeout=7200 \
    -s ssoSessionMaxLifespan=36000
fi

# 2. Create Backend / Service Client (Confidential - e.g., Spring Boot / Microservices)
BACKEND_CLIENT="appointment-system-dev"
if ! $KCADM get clients -r "${REALM}" -q clientId="${BACKEND_CLIENT}" | grep -q "\"clientId\" : \"${BACKEND_CLIENT}\""; then
  echo "Creating public client '${BACKEND_CLIENT}'..."
  $KCADM create clients -r "${REALM}" \
    -s clientId="${BACKEND_CLIENT}" \
    -s enabled=true \
    -s protocol=openid-connect \
    -s publicClient=true \
    -s standardFlowEnabled=false \
    -s directAccessGrantsEnabled=true \
    -s 'redirectUris=["http://localhost:8080/*"]' \
    -s 'webOrigins=["http://localhost:8080"]'
else
  echo "Client '${BACKEND_CLIENT}' already exists."
fi

# 3. Create Frontend / SPA Client (Public - e.g., React/Angular/Next.js)
FRONTEND_CLIENT="appointment-frontend"
if ! $KCADM get clients -r "${REALM}" -q clientId="${FRONTEND_CLIENT}" | grep -q "\"clientId\" : \"${FRONTEND_CLIENT}\""; then
  echo "Creating public client '${FRONTEND_CLIENT}'..."
  $KCADM create clients -r "${REALM}" \
    -s clientId="${FRONTEND_CLIENT}" \
    -s enabled=true \
    -s protocol=openid-connect \
    -s publicClient=true \
    -s standardFlowEnabled=true \
    -s directAccessGrantsEnabled=true \
    -s 'redirectUris=["http://localhost:3000/*","http://localhost:8080/*"]' \
    -s 'webOrigins=["http://localhost:3000","http://localhost:8080"]' \
    -s 'attributes={"pkce.code.challenge.method":"S256"}'
else
  echo "Client '${FRONTEND_CLIENT}' already exists."
fi

# 3.5 Add Audience Mapper so tokens include BACKEND_CLIENT in 'aud'
add_audience_mapper() {
  local TARGET_CLIENT_ID="$1"
  local AUDIENCE_CLIENT_ID="$2"
  local MAPPER_NAME="${AUDIENCE_CLIENT_ID}-audience"

  local CLIENT_UUID
  CLIENT_UUID=$($KCADM get clients -r "${REALM}" -q clientId="${TARGET_CLIENT_ID}" --fields id --format csv --noquotes)

  if [ -z "${CLIENT_UUID}" ]; then
    echo "Error: Could not find UUID for client '${TARGET_CLIENT_ID}'"
    return 1
  fi

  if ! $KCADM get "clients/${CLIENT_UUID}/protocol-mappers/models" -r "${REALM}" | grep -q "\"name\" : \"${MAPPER_NAME}\""; then
    echo "Adding audience mapper '${MAPPER_NAME}' to '${TARGET_CLIENT_ID}'..."
    $KCADM create "clients/${CLIENT_UUID}/protocol-mappers/models" -r "${REALM}" \
      -s name="${MAPPER_NAME}" \
      -s protocol=openid-connect \
      -s protocolMapper=oidc-audience-mapper \
      -s 'config."included.client.audience"="'"${AUDIENCE_CLIENT_ID}"'"' \
      -s 'config."id.token.claim"="false"' \
      -s 'config."access.token.claim"="true"'
  else
    echo "Audience mapper '${MAPPER_NAME}' already exists on '${TARGET_CLIENT_ID}'."
  fi
}

add_audience_mapper "${FRONTEND_CLIENT}" "${BACKEND_CLIENT}"
add_audience_mapper "${BACKEND_CLIENT}" "${BACKEND_CLIENT}"

# 3.6 Add Flat Realm Roles Mapper so tokens include top-level "roles": [...]
add_realm_roles_mapper() {
  local TARGET_CLIENT_ID="$1"
  local MAPPER_NAME="flat-realm-roles"

  local CLIENT_UUID
  CLIENT_UUID=$($KCADM get clients -r "${REALM}" -q clientId="${TARGET_CLIENT_ID}" --fields id --format csv --noquotes)

  if [ -z "${CLIENT_UUID}" ]; then
    echo "Error: Could not find UUID for client '${TARGET_CLIENT_ID}'"
    return 1
  fi

  if ! $KCADM get "clients/${CLIENT_UUID}/protocol-mappers/models" -r "${REALM}" | grep -q "\"name\" : \"${MAPPER_NAME}\""; then
    echo "Adding flat realm roles mapper '${MAPPER_NAME}' to '${TARGET_CLIENT_ID}'..."
    $KCADM create "clients/${CLIENT_UUID}/protocol-mappers/models" -r "${REALM}" \
      -s name="${MAPPER_NAME}" \
      -s protocol=openid-connect \
      -s protocolMapper=oidc-usermodel-realm-role-mapper \
      -s 'config."claim.name"="roles"' \
      -s 'config."jsonType.label"="String"' \
      -s 'config."multivalued"="true"' \
      -s 'config."id.token.claim"="true"' \
      -s 'config."access.token.claim"="true"' \
      -s 'config."userinfo.token.claim"="true"'
  else
    echo "Flat realm roles mapper '${MAPPER_NAME}' already exists on '${TARGET_CLIENT_ID}'."
  fi
}

#add_realm_roles_mapper "${FRONTEND_CLIENT}"
add_realm_roles_mapper "${BACKEND_CLIENT}"

# 4. Create Realm Roles
for ROLE in ADMINISTATOR CUSTOMER TELLER; do
  if ! $KCADM get "roles/${ROLE}" -r "${REALM}" >/dev/null 2>&1; then
    echo "Creating realm role '${ROLE}'..."
    $KCADM create roles -r "${REALM}" -s name="${ROLE}"
  fi
done

# 5. Create a default test user (username: test.customer / password: TestCustomer123)
#TEST_USER="test.customer"
TEST_USER="sarah.jenkins@test.appointment.co"
if ! $KCADM get users -r "${REALM}" -q username="${TEST_USER}" | grep -q "\"username\" : \"${TEST_USER}\""; then
  echo "Creating test user '${TEST_USER}'..."
  $KCADM create users -r "${REALM}" \
    -s email="${TEST_USER}" \
    -s firstName="Sarah" \
    -s lastName="Jenkins" \
    -s enabled=true \
    -s emailVerified=true

  $KCADM set-password -r "${REALM}" \
    --username "${TEST_USER}" \
    --new-password "TestCustomer123"

  $KCADM add-roles -r "${REALM}" \
    --uusername "${TEST_USER}" \
    --rolename CUSTOMER
fi

# 6. Create Dedicated Confidential Client for Keycloak Admin API Calls
ADMIN_CLIENT="appointment-admin-cli"
if ! $KCADM get clients -r "${REALM}" -q clientId="${ADMIN_CLIENT}" | grep -q "\"clientId\" : \"${ADMIN_CLIENT}\""; then
  echo "Creating public admin client '${ADMIN_CLIENT}'..."
  $KCADM create clients -r "${REALM}" \
    -s clientId="${ADMIN_CLIENT}" \
    -s enabled=true \
    -s protocol=openid-connect \
    -s publicClient=true \
    -s standardFlowEnabled=false \
    -s directAccessGrantsEnabled=true
else
  echo "Client '${ADMIN_CLIENT}' already exists."
fi

# 6. Create Service User (must use email as username because registrationEmailAsUsername=true)
SERVICE_USER="svc-appointment@test.appointment.co"
SERVICE_USER_PASSWORD="${KEYCLOAK_SERVICE_USER_PASSWORD:-ServiceAdmin123}"

if ! $KCADM get users -r "${REALM}" -q username="${SERVICE_USER}" | grep -q "\"username\" : \"${SERVICE_USER}\""; then
  echo "Creating service user '${SERVICE_USER}'..."
  $KCADM create users -r "${REALM}" \
    -s email="${SERVICE_USER}" \
    -s firstName="Appointment" \
    -s lastName="Service Account" \
    -s enabled=true \
    -s emailVerified=true

  $KCADM set-password -r "${REALM}" \
    --username "${SERVICE_USER}" \
    --new-password "${SERVICE_USER_PASSWORD}"
else
  echo "Service user '${SERVICE_USER}' already exists."
fi

# Always ensure 'view-users' and 'manage-users' roles from 'realm-management' are assigned
  echo "Ensuring 'view-users(includes query-users)','manage-users' roles are assigned to '${SERVICE_USER}'..."
  $KCADM add-roles -r "${REALM}" \
    --uusername "${SERVICE_USER}" \
    --cclientid realm-management \
    --rolename view-users \
    --rolename manage-users \
    --rolename view-realm \
    --rolename query-realms

# 7. Admin API audience check(KC 26.8.2+): give clients the kc-admin-api scope
add_admin_api_scope() {
  local TARGET_CLIENT_ID="$1"
  local CID SID
  CID=$($KCADM get clients -r "${REALM}" -q clientId="${TARGET_CLIENT_ID}" --fields id --format csv --noquotes)
  SID=$($KCADM get client-scopes -r "${REALM}" --fields id,name --format csv --noquotes | grep ',kc-admin-api$' | cut -d, -f1)

  if [ -z "${CID}" ] || [ -z "${SID}" ]; then
    echo "Error: client or kc-admin-api scope not found"; return 1
  fi
  echo "Assigning kc-admin-api to '${TARGET_CLIENT_ID}'..."
  $KCADM update "clients/${CID}/default-client-scopes/${SID}" -r "${REALM}" -n
}

add_admin_api_scope "${ADMIN_CLIENT}"

echo "Keycloak initialization complete for realm '${REALM}'!"