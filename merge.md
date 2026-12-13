## Format title of merge request
```
🔀 merge: JIRA#[jiraTicket] [message]
```

## Format description of merge request
```
## 📖 Summary
[message]

## 🛠️ Changes
[list]

## 📝 Notes
[list]
```

## Format checklist resolved MR review
```
## 🎯 Resolved Review Feedback
1. ✅ Agreed -> dead code
2. 🆗 Confirmed -> msg
```

## Format review MR coworker
```
# 🔍 Code Review

### 🚀 What Looks Great
Highlights of well-written logic, clean architecture, or good practices worth keeping. 
[list]

### 💡 Suggestions & Nitpicks
Non-blocking ideas for improvement, minor refactoring, or code style adjustments. 

1. 💡 Suggestion -> `[location of issue]` [Saran perbaikan performa atau best practice] 
2. 🧹 Nitpick -> `[location of issue]` [Saran minor seperti penamaan variabel] 

### ❓ Questions
Reviewed and confirmed the approach for this section. Minor scope; updated the relevant documentation as part of the review. 
[list]

### 🚨 Blockers (Must Fix)
Critical issues, bugs, or security risks that must be resolved before merging. 
[list]

---

✅ **Approved (LGTM)**  
🔄 **Request Changes** (Perlu revisi pada poin Blocker terlebih dahulu)
```