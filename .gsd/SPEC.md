# SPEC.md — Rabitar

**Status:** FINALIZED  
**Version:** 0.1.0  
**Last updated:** 2026-12-23

## Vision
Rabitar is a Play Store-ready Android job & internship discovery app for Indian students and early-career talent, covering both India and global opportunities (visa sponsorship, relocation, fellowships, remote).

## Core Requirements
1. **Job Discovery:** India + international opportunities with Visa Sponsored, Relocation, Fellowship, and Remote tags.
2. **Tinder-Style Matching:** Swipeable job card deck (`Swipe right = Match & Auto-Apply`, `Swipe left = Skip`).
3. **Resume Intelligence & Country-Specific CV:** One master CV generates tailored CVs formatted for India, US, UK, and EU employers, with full version history.
4. **Personalized Outreach:** Separate drafts for `Recruiter`, `HR`, `Hiring Manager`, and `Referral`.
5. **Approval-First Auto-Apply:** Always show `WHAT RECRUITERS GET` preview + require explicit `Approve & Submit`.
6. **Live AI Chat:** Free-tier Gemini (`gemini-2.5-flash`) client-side integration with profile/job context (`AiChatService`).
7. **Clean UI:** Native Light (`#F5F4F0`) & Dark (`#151513`) modes, Lato + SansSerif typography, `>=48dp` touch targets, zero extra text bloat.
8. **Future Backend Phases:** Firebase Auth/Firestore/Storage, encrypted CV storage, Telegram bot + Web app, Hybrid AI routing.
