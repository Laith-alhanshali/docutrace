# Payment Service Runbook

## Overview

The payment service (payment-svc) handles card authorisations for the web shop.
It runs on three hosts behind the internal load balancer and writes to the
payments database. On-call engineers own it outside business hours.

## Restarting the service

Restart the payment service only when health checks fail for more than five minutes.
SSH into the affected host and run: sudo systemctl restart payment-svc.
Wait two minutes, then confirm the service is healthy with: curl localhost:8080/health.
If the service does not come back within two minutes, page the on-call engineer.

## Checking the logs

Application logs are written to /var/log/payment/app.log and rotated daily.
Search for ERROR lines first. Timeouts to the card network usually appear as
"gateway timeout" and are safe to ignore if they occur fewer than ten times per hour.

## Database rules

Never restart the payments database without approval from the DBA team.
Long-running queries can be cancelled by the on-call engineer, but schema changes
require a ticket and a maintenance window announced 48 hours in advance.

## Escalation

If card authorisations fail for more than ten minutes, declare a major incident.
Notify the payments team lead and post updates in the incident channel every 15 minutes.