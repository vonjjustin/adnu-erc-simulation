# Testing Guide

This guide provides a short demonstration and manual test cases for the ADNU ERC Simulation System. Compile the application using the instructions in [README.md](README.md), then launch it with a fixed starting time:

```bash
java -cp out app.ERCSystem --plain --start=2026-12-10T09:00
```

Use fictional student IDs, such as `DEMO-001`. Restart the program for each independent scenario unless the steps specify otherwise. All records reset on exit. Press Enter whenever prompted to continue.

## Quick Demonstration

1. Open **Computer Sessions → Start Session**. Enter `DEMO-001` and seat `1`. The seat becomes occupied, with an expected time-out of 11:00 AM.
2. Return to the main menu and choose **Advance Clock**. Enter `180`. The simulated time becomes 12:00 PM, and seat 1 is overdue.
3. Open **Computer Sessions → End Session** and select seat 1. The seat becomes available and a PHP 20 penalty is recorded.
4. Return to the main menu, open **Penalty Settlement**, and select the unpaid penalty. Enter `50` as payment. The receipt should show PHP 20 due and PHP 30 change.
5. Open **Document Services → Yes → Printing → Black & White**. Enter `5` pages, student ID `DEMO-001`, and payment of `20`. The receipt should show PHP 10 cost and PHP 10 change.
6. Return to the dashboard and inspect both reports under **System Reports**. The session report should show one completed session, PHP 20 collected penalties, and PHP 0 outstanding. The document services report should show PHP 10 service revenue.

## Additional Manual Test Cases

These are expected outcomes derived from the source code. They are a checklist for further testing, not a claim that every scenario has been executed.

| ID | Scenario | Steps | Expected result |
| --- | --- | --- | --- |
| TC-01 | Start a session | Start a session at 9:00 AM on seat 1 | Seat occupied; deadline 11:00 AM |
| TC-02 | Duplicate allocation | Start a second session with another ID on occupied seat 1 | Request rejected |
| TC-03 | Duplicate student | Start another session using the same student ID on a different seat | Request rejected |
| TC-04 | Invalid seat | Enter seat 33 when starting a session | Error; seat selection requested again |
| TC-05 | Maintenance | Set seat 2 to maintenance through Resource Management; attempt to start a session there | Seat unavailable; allocation rejected |
| TC-06 | Renewal | Start at 9:00 AM; advance 60 minutes; renew | New deadline 12:00 PM |
| TC-07 | Transfer | Start on seat 1 at 9:00 AM; advance 30 minutes; transfer to seat 2 | Seat 1 available, seat 2 occupied; new deadline 11:30 AM |
| TC-08 | Exact deadline | End a 9:00 AM session after advancing 120 minutes | No penalty |
| TC-09 | Partial overtime | End a 9:00 AM session after advancing 150 minutes | PHP 10 penalty |
| TC-10 | Full hour overtime | End a 9:00 AM session after advancing 180 minutes | PHP 20 penalty |
| TC-11 | Insufficient payment | Request five black-and-white printing pages; enter PHP 5 | Payment rejected; retry allowed |
| TC-12 | Paper purchase | Choose No in Document Services; purchase two short-paper bundles | PHP 10 due; 14 sheets purchased after payment |
| TC-13 | Scanning | Request three scanning pages | PHP 30 due |
| TC-14 | Photocopy | Request two colored A4 photocopy pages | PHP 20 due |
| TC-15 | Printer maintenance | Set printer to maintenance; attempt printing | Printing unavailable |
| TC-16 | Closed hours | Start with `--start=2026-12-10T18:00`; attempt a new session or document service | Operation rejected |
| TC-17 | Closing-time cap | Start with `--start=2026-12-10T17:30`; start a session | Deadline 6:00 PM, not 7:30 PM |
| TC-18 | Invalid clock advance | Enter 0 or 1441 under Advance Clock | Error; time unchanged |
| TC-19 | Reports | Complete a paid service and inspect Document Services Report | Paid record and revenue shown |
| TC-20 | Exit and restart | Create a session, exit, then relaunch | Previous session records no longer present |

## Verification Notes

The source files in the supplied ZIP compiled successfully using OpenJDK 21 with `javac --release 17`. A plain-console startup and exit, session creation, clock advancement, overdue session completion, penalty payment, black-and-white printing payment, and opening both report screens were exercised successfully. The remaining scenarios above are provided for manual verification; this is not a full automated test suite.
