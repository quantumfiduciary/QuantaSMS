# Quanta API Gateway

Optional local HTTP API for sending SMS. **Disabled by default.**

Enable in **Settings → Developer → API Gateway**.

## Authentication

Basic auth using credentials configured in Developer settings (default username: `quanta`).

## Send message

```bash
curl -X POST -u quanta:YOUR_PASSWORD \
  -H "Content-Type: application/json" \
  -d '{"textMessage":{"text":"Hello"},"phoneNumbers":["+15551234567"]}' \
  http://DEVICE_IP:8080/message
```

## Notes

- Requires the gateway toggle enabled and local-only mode disabled
- LAN access only by default; bind address is `0.0.0.0`
- No cloud relay; requests are handled on-device
- GPL v3 applies to this integration
