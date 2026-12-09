# My Money Tracker (Android starter)

## Included
- Original Compose dashboard
- Manual credit/debit entry
- Local on-device transaction storage
- Basic bank SMS parser
- Optional inbox scan and incoming SMS receiver
- INR display

## Open in Android Studio
1. Extract the ZIP.
2. Open Android Studio and choose **Open**.
3. Select the `MyMoneyTracker` folder.
4. Allow Gradle sync to finish.
5. Connect an Android phone with USB debugging enabled, or use an emulator.
6. Press **Run**.

## Important SMS notes
- SMS access is optional. Manual transaction entry works without SMS permission.
- The starter parser uses simple keyword/amount matching and is not guaranteed to understand every bank's message format.
- SMS-detected entries are labelled for review. Check the amount and transaction type against your bank statement before relying on them.
- This starter stores data locally in app preferences and does not upload it.
- Google Play restricts SMS permissions for most apps. This prototype targets API 32 for a personal sideloaded test; publishing requires reviewing current Google Play SMS/Call Log policy and target SDK requirements.
- Never share OTPs, PINs, passwords, or full card/account details.
