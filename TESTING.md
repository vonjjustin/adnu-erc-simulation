# Testing Guide

This guide provides a short demonstration and manual test cases for the ADNU ERC Simulation System. Compile the application using the instructions in [README.md](README.md)

Restart the program for each independent scenario unless the steps specify otherwise. All records reset on exit. Press Enter whenever prompted to continue.

## Quick Demonstration

1. Open **Computer Sessions → Start Session**. Enter `DEMO-001` and seat `1`. The seat becomes occupied, with an expected time-out of 11:00 AM.
2. Return to the main menu and choose **Advance Clock**. Enter `180`. The simulated time becomes 12:00 PM, and seat 1 is overdue.
3. Open **Computer Sessions → End Session** and select seat 1. The seat becomes available and a PHP 20 penalty is recorded.
4. Return to the main menu, open **Penalty Settlement**, and select the unpaid penalty. Enter `50` as payment. The receipt should show PHP 20 due and PHP 30 change.
5. Open **Document Services → Yes → Printing → Black & White**. Enter `5` pages, student ID `DEMO-001`, and payment of `20`. The receipt should show PHP 10 cost and PHP 10 change.
6. Return to the dashboard and inspect both reports under **System Reports**. The session report should show one completed session, PHP 20 collected penalties, and PHP 0 outstanding. The document services report should show PHP 10 service revenue.

This walkthrough was executed against the compiled program and produced exactly the figures above (PHP 20 penalty, PHP 20 due / PHP 30 change on settlement, PHP 10 cost / PHP 10 change on printing, PHP 20 collected / PHP 0 outstanding, PHP 10 service revenue).

## Manual Test Cases

All 20 cases below were executed against the compiled program (`javac --release 17 -encoding UTF-8 -d out app/*.java resources/*.java services/*.java sessions/*.java transactions/*.java`, then run with `--plain` and a fixed `--start`). The **Actual Result** column reports what the program printed for that run, not an assumption of what it should do. **All 20 cases passed** — the actual result matched the documented rule in every case.

| ID | Scenario | Steps | Actual Result |
| --- | --- | --- | --- |
| TC-01 | Start a session | `--start=2026-12-10T09:00`; Computer Sessions → Start Session → ID `TC01`, seat `1` | Session `SES-001` created on seat `01`; Status `ACTIVE`; **Expected Time-Out: 11:00 AM**. Dashboard showed seat 01 as Occupied (`O`) immediately after. |
| TC-02 | Duplicate allocation | Start a session (`TC02A`, seat `1`); from the submenu, start a second session (`TC02B`) on the same seat `1` | Second attempt failed with **`Error: Computer is not available.`**; seat 1 remained assigned to `TC02A` only. |
| TC-03 | Duplicate student | Start a session (`TC03`, seat `1`); start another session using the same ID `TC03` on seat `2` | Second attempt failed with **`Error: Student already has an unfinished session.`**; no second session was created. |
| TC-04 | Invalid seat | Start Session → ID `TC04`, seat `33` | **`Error: Seat must be from 1 to 32.`**, and the program re-prompted `Seat number:` on the same attempt without discarding the student ID. Entering `5` next succeeded and created the session on seat `05`. |
| TC-05 | Maintenance | Resource Management → Manage Computer Seats → seat `2` → Set Maintenance; then Start Session → ID `TC05`, seat `2` | Seat 2 status changed to **`MAINTENANCE`** ("Resource status updated successfully."); the subsequent session attempt on seat 2 failed with **`Error: Computer is not available.`**. |
| TC-06 | Renewal | Start at 9:00 AM (seat `1`); Advance Clock `60`; Renew Session on seat `1` | Renewal succeeded; **Expected Time-Out moved from 11:00 AM to 12:00 PM**; Total Usage shown as 60 minutes at the time of renewal; Status `ACTIVE`. |
| TC-07 | Transfer | Start on seat `1` at 9:00 AM; Advance Clock `30`; Transfer Seat from `1` to `2` | Transfer succeeded; session now shows **Seat Number 02**, Current Seat Time-In **09:30 AM**, **Expected Time-Out 11:30 AM**; seat 1 returned to Available and seat 2 became Occupied on the dashboard. |
| TC-08 | Exact deadline | Start at 9:00 AM; Advance Clock `120`; End Session on seat `1` | Session ended exactly at the 11:00 AM deadline; Status `COMPLETED`; Total Usage 120 minutes; **Penalty: PHP 0** (no overtime charged). |
| TC-09 | Partial overtime | Start at 9:00 AM; Advance Clock `150`; End Session on seat `1` | Session ended at 11:30 AM (30 minutes late); Total Usage 150 minutes; **Penalty: PHP 10**. |
| TC-10 | Full hour overtime | Start at 9:00 AM; Advance Clock `180`; End Session on seat `1` | Session ended at 12:00 PM (60 minutes late); Total Usage 180 minutes; **Penalty: PHP 20**. |
| TC-11 | Insufficient payment | Document Services → Yes → Printing → Black & White, 5 pages, ID `TC11`; tender `5` (cost is PHP 10) | First attempt rejected with **`Invalid payment: Insufficient payment: PHP 5.00 tendered, PHP 10.00 due.`**; the prompt reappeared immediately. Retrying with `10` succeeded — receipt showed Total Cost PHP 10.00, Change PHP 0.00. |
| TC-12 | Paper purchase | Document Services → No → Short paper, quantity `2`, ID `TC12`, tender `10` | Receipt showed Bundles Purchased: 2, Price Per Bundle: PHP 5.00, **Sheets Purchased: 14**, Total Cost: PHP 10.00, Change: PHP 0.00. |
| TC-13 | Scanning | Document Services → Yes → Scanning, 3 pages, ID `TC13`, tender `30` | Receipt showed Pages: 3, Rate Per Page: PHP 10.00, **Total Cost: PHP 30.00**, Change: PHP 0.00. |
| TC-14 | Photocopy | Document Services → Yes → Photocopy → Colored → A4, 2 pages, ID `TC14`, tender `20` | Receipt showed Pages: 2, Rate Per Page: PHP 10.00, **Total Cost: PHP 20.00**, Change: PHP 0.00. |
| TC-15 | Printer maintenance | Resource Management → Manage Printer → Set Maintenance; then Document Services → Yes → Printing | Printer status changed to **`MAINTENANCE`**; the printing menu never opened — program immediately showed **`Printer is unavailable: MAINTENANCE`**. |
| TC-16 | Closed hours | `--start=2026-12-10T18:00`; attempt Start Session; attempt Document Services | Dashboard showed **`CLOSED`** at 06:00:00 PM. Start Session failed with **`Error: The ERC is currently closed. New sessions, renewals and transfers are unavailable.`** Document Services printed **`The ERC is currently CLOSED. Document Services are unavailable.`** without opening the service menu. |
| TC-17 | Closing-time cap | `--start=2026-12-10T17:30`; Start Session on seat `1` | Session created with **Expected Time-Out: 06:00 PM** (capped at closing), not 7:30 PM. |
| TC-18 | Invalid clock advance | Advance Clock → enter `0`; then enter `-5` | Both attempts rejected with **`Error: Enter positive minutes.`**; the dashboard clock stayed at `09:00:00 AM` (unchanged) after both failed attempts. |
| TC-19 | Reports | Document Services → Yes → Scanning, 2 pages, ID `TC19`, tender `20`; then System Reports → Document Services Report | Report listed `TXN-001 / TC19 / Scanning Service / 2026-12-10 / 2 pages / PHP 20.00 / PAID`, and the summary showed the PHP 20.00 under Service Revenue / Total Collected. |
| TC-20 | Exit and restart | Run 1: start a session (`TC20`, seat `1`), then exit. Run 2 (fresh process, same `--start`): open Computer Sessions → View Active Sessions | Run 1 created `SES-001` successfully. Run 2 (new process) showed **`No active sessions found.`** and **Total active sessions: 0** — confirming no data persists across restarts, as the system is in-memory only. |
