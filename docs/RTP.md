# LOST SLOT — Return-To-Player (RTP) & PAR Sheet

**Math Model Version:** `1.0.0-calibrated-56`  
**Engine Implementation:** `com.lostslot.domain.service.SlotEngineService` & `ReelStripConfig`  
**Verification Engine:** `com.lostslot.domain.service.RtpSimulationService`  
**Live API Endpoint:** `GET /api/rtp`

---

## 1. Executive Summary

| Metric | Value | Notes |
| --- | --- | --- |
| **Grid Geometry** | `5 Reels × 3 Rows` | 15 visible cells per spin |
| **Active Paylines** | `20` (Fixed) | Evaluated left-to-right starting on Reel 1 |
| **Virtual Reel Strip Length** | `56 stops / reel` | Exact cycle size: `56^5 = 550,731,776` combinations |
| **Certified Total RTP** | **97.19%** | `± 1.45%` at 95% CI (1,000,000 simulated paid spins) |
| **Theoretical House Edge** | **2.81%** | `100% − 97.19%` |
| **Hit Frequency (Any Win)** | **49.14%** | ~1 in `2.04` paid rounds |
| **Free Spins Trigger Rate** | **1.049%** | ~1 in `95.3` paid spins (`3+ SCATTER` anywhere) |
| **Volatility Rating** | **Medium–High** | Round return Standard Deviation (`SD`) = **7.40** |
| **Max Win Observed (1M spins)** | **3,472.48× Bet** | Single paid cycle including Free Spins / Jackpot |
| **Allowed Total Bets** | `$1, $2, $5, $10, $20, $50, $100` | Exact cent `lineBet = totalBet / 20` |

---

## 2. RTP Component Breakdown (1,000,000-Spin Certification)

Simulated with deterministic seed `20261208L` at `$5.00` total wager (`$5,000,000.00` total wagered across `1,000,000` paid rounds + `95,005` triggered Free Spins):

| Component | Simulated RTP (%) | Share of Total RTP | Notes |
| --- | ---: | ---: | --- |
| **Base Game — Line Wins** | **67.62%** | 69.6% | 20 paylines + Wild substitution |
| **Base Game — Scatter Pays** | **2.66%** | 2.7% | 3 / 4 / 5 Scatters (`2× / 10× / 50×` total bet) |
| **Free Spins Bonus Round** | **24.03%** | 24.7% | 8 / 12 / 15 FS, escalating `2× → 5×` multiplier + retriggers |
| **Progressive Jackpots** | **2.88%** | 3.0% | `2.00%` progressive meter growth + `~0.88%` seed/5-Wild funding |
| **TOTAL RTP** | **97.19%** | **100.0%** | **95% CI: `[95.74%, 98.64%]`** |

### Confidence Interval Formula

$$\text{CI}_{95\%} = \pm 1.96 \times \frac{\sigma}{\sqrt{N}} \times 100\%$$

With $\sigma = 7.40$ and $N = 1,000,000$:

$$\text{CI}_{95\%} = \pm 1.96 \times \frac{7.40}{1000} \times 100\% = \pm 1.45\%$$

---

## 3. Paytable & Symbol RTP Contributions

Line symbols pay multiples of **Line Bet** (`totalBet / 20`) left-to-right on all 20 paylines. `SCATTER` pays multiples of **Total Bet** anywhere on the 5×3 grid.

| Symbol | Category | 3× Pay | 4× Pay | 5× Pay | Pay Basis | 1M-Spin RTP Contribution (%) |
| --- | --- | ---: | ---: | ---: | --- | ---: |
| `WILD` (Lost Relic Compass) | Wild | `40×` | `160×` | `600×` | Line Bet | `0.60%` *(pure Wild lines)* |
| `SCATTER` (Ancient Temple Portal) | Scatter | `2×` | `10×` | `50×` | Total Bet | `2.92%` *(Base + FS scatters)* |
| `EXPLORER` (Relic Explorer) | High | `30×` | `120×` | `400×` | Line Bet | `11.38%` |
| `IDOL` (Lost Golden Idol) | High | `25×` | `90×` | `300×` | Line Bet | `9.06%` |
| `CHEST` (Sunken Treasure Chest) | High | `20×` | `70×` | `220×` | Line Bet | `6.98%` |
| `AMULET` (Sun Scarab Amulet) | High | `15×` | `50×` | `160×` | Line Bet | `8.47%` |
| `ACE` (Stone Rune A) | Low | `10×` | `30×` | `90×` | Line Bet | `11.67%` |
| `KING` (Stone Rune K) | Low | `8×` | `24×` | `75×` | Line Bet | `13.23%` |
| `QUEEN` (Stone Rune Q) | Low | `6×` | `20×` | `60×` | Line Bet | `14.32%` |
| `JACK` (Stone Rune J) | Low | `5×` | `16×` | `50×` | Line Bet | `15.69%` |

> **Wild Substitution Precedence Rule:** `WILD` substitutes for every symbol except `SCATTER`. When a payline begins with `WILD` symbols followed by a regular symbol, the engine evaluates both the pure-`WILD` match and the substituted regular-symbol match and awards strictly the **higher** payout (e.g., `WILD-WILD-WILD-EXPLORER` pays `4× EXPLORER = 120×`, whereas `WILD-WILD-WILD-JACK` pays `3× WILD = 40×`).

---

## 4. Virtual Reel Strip Distribution (56 Stops per Reel)

Every reel strip contains **56 stops** with distinct randomized symbol interleaving across Reels 1–5 (`ReelStripConfig.defaultStrips()`):

| Symbol | Reel 1 | Reel 2 | Reel 3 | Reel 4 | Reel 5 | Stop Weight / Reel |
| --- | ---: | ---: | ---: | ---: | ---: | ---: |
| `WILD` | 3 | 3 | 3 | 3 | 3 | `5.36%` |
| `SCATTER` | 2 | 2 | 2 | 2 | 2 | `3.57%` |
| `EXPLORER` | 4 | 4 | 4 | 4 | 4 | `7.14%` |
| `IDOL` | 4 | 4 | 4 | 4 | 4 | `7.14%` |
| `CHEST` | 4 | 4 | 4 | 4 | 4 | `7.14%` |
| `AMULET` | 5 | 5 | 5 | 5 | 5 | `8.93%` |
| `ACE` | 7 | 7 | 7 | 7 | 7 | `12.50%` |
| `KING` | 8 | 8 | 8 | 8 | 8 | `14.29%` |
| `QUEEN` | 9 | 9 | 9 | 9 | 9 | `16.07%` |
| `JACK` | 10 | 10 | 10 | 10 | 10 | `17.86%` |
| **Total Stops** | **56** | **56** | **56** | **56** | **56** | **100.00%** |

---

## 5. Bonus Features & Progressive Jackpot Math

### Free Spins & Escalating Relic Multiplier
- **Trigger:** Landing `3`, `4`, or `5` `SCATTER` symbols anywhere awards **8**, **12**, or **15 Free Spins**.
- **Starting Multiplier:** `2×` for 3–4 Scatters; `3×` for 5 Scatters.
- **Escalation:** Every winning Free Spin increases the active multiplier by `+1×` up to a maximum of **`5×`** (`SlotSession.MAX_FREE_SPIN_MULTIPLIER`).
- **Retriggers:** Landing `3+` Scatters during Free Spins adds extra Free Spins (`+8 / +12 / +15`) while preserving the escalated multiplier.
- **Bet Lock:** Changing bet size is rejected (`INVALID_BET`) while Free Spins remain active.

### Progressive Lost Relic Jackpots (Bet-Invariant Fairness)
Every paid wager contributes **2.00%** into the 4 shared pools tracked internally at **4 decimal places** (sub-cent precision in `JackpotPool`, eliminating rounding inflation on `$1.00` wagers):

| Tier | Seed Amount | Contribution Rate | Mystery Tier Weight | 5-Wild Line Weight |
| --- | ---: | ---: | ---: | ---: |
| **MINI** | `$50.00` | `0.60%` | `65.0%` | — |
| **MINOR** | `$250.00` | `0.50%` | `25.0%` | `55.0%` |
| **MAJOR** | `$1,500.00` | `0.50%` | `8.5%` | `30.0%` |
| **GRAND** | `$10,000.00` | `0.40%` | `1.5%` | `15.0%` |

- **Mystery Trigger Formula:** On paid spins, trigger probability scales strictly linearly with wager size:
  $$P_{\text{mystery}}(\text{bet}) = \min(0.05,\; \text{bet} \times 0.000016)$$
  This guarantees the progressive Jackpot RTP remains uniform across all 7 bet levels (`$1` through `$100`).
- **5-Wild Payline Guarantee:** Landing 5 `WILD` symbols on any active payline guarantees a `MINOR`, `MAJOR`, or `GRAND` jackpot award.

---

## 6. Win-Tier Frequency Distribution (1,000,000 Paid Rounds)

| Win Tier | Threshold | Hits in 1M Rounds | Frequency |
| --- | --- | ---: | --- |
| **BIG WIN** | `10× – 24.99× Bet` | `7,880` | `1 in 127` spins (`0.788%`) |
| **MEGA WIN** | `25× – 49.99× Bet` | `3,017` | `1 in 331` spins (`0.302%`) |
| **EPIC WIN** | `≥ 50× Bet` | `1,191` | `1 in 840` spins (`0.119%`) |
| **JACKPOT** | Any Tier (`MINI`–`GRAND`) | `90` | `1 in 11,111` spins (`0.009%`) |

---

## 7. Reproducing & Auditing the RTP

### Run Automated JUnit RTP Certification Suite
```bash
cd backend
mvn test -Dtest=RtpVerificationTest
```

### Query Certified RTP Spec via REST API
```bash
curl http://localhost:8080/api/rtp
```
