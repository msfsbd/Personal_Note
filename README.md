# 📝 Personal Note (NoteBook)

**Personal Note** হলো একটি নিরাপদ, আধুনিক এবং ফিচার-সমৃদ্ধ অ্যান্ড্রয়েড নোট-টেকিং অ্যাপ। এটি আপনার প্রতিদিনের নোট, টাস্ক এবং গুরুত্বপূর্ণ তথ্য নিরাপদে সংরক্ষণ ও পরিচালনা করতে সাহায্য করে।

---

## ✨ ফিচারসমূহ (Features)

- 🔒 **বায়োমেট্রিক সিকিউরিটি (Biometric Lock):** ফিঙ্গারপ্রিন্ট, ফেস আনলক বা ডিভাইস পিন দিয়ে অ্যাপ লক রাখার সুবিধা।
- ☁️ **গুগল ড্রাইভ ব্যাকআপ (Google Drive Backup):** এক ক্লিকে গুগল ড্রাইভে নোট ক্লাউড ব্যাকআপ এবং রিস্টোর।
- 📦 **লোকাল এনক্রিপ্টেড ব্যাকআপ (Local Backup):** পাসওয়ার্ড এবং Zip4j এনক্রিপশনসহ লোকাল স্টোরেজে ব্যাকআপ ফাইল সেভ ও রিস্টোর করার সুবিধা।
- 🏷️ **ক্যাটাগরি ম্যানেজমেন্ট (Category Management):** প্রয়োজন অনুযায়ী ক্যাটাগরি তৈরি, রি-অর্ডার এবং ফিল্টার করার সুবিধা।
- 🎨 **মেটেরিয়াল ৩ ডিজাইন (Material 3 UI):** আধুনিক ইউআই, গ্রিড (Grid) এবং লিস্ট (List) ভিউ মোড সুইচার।
- 🌙 **ডার্ক ও লাইট থিম (Dark & Light Mode):** চোখের স্বাচ্ছন্দ্যের জন্য ডার্ক ও লাইট থিমের সাপোর্ট।
- 🔍 **দ্রুত সার্চ ও ফিল্টারিং:** খুব সহজেই নোটের শিরোনাম বা বিষয়বস্তু অনুসন্ধান।

---

## 🛠️ টেক স্ট্যাক (Tech Stack & Architecture)

- **Language:** Java 17
- **UI Architecture:** Android Material Design 3 (ViewBinding, ConstraintLayout, Material Components)
- **Minimum SDK:** Android 7.0 (API Level 24)
- **Target SDK:** Android 14+ (API Level 36)
- **Dependencies & Libraries:**
  - `androidx.biometric`: বায়োমেট্রিক অথেন্টিকেশনের জন্য
  - `com.google.android.gms:play-services-auth`: গুগল সাইন-ইন
  - `com.google.apis:google-api-services-drive`: গুগল ড্রাইভ এপিআই ক্লাউড ব্যাকআপের জন্য
  - `net.lingala.zip4j`: পাসওয়ার্ড সংরক্ষিত ব্যাকআপ জিফ ফাইলের জন্য

---

## 🚀 গিটহাব থেকে প্রজেক্ট রান করার নিয়ম (How to Setup & Run)

### পূর্বশর্ত (Prerequisites)
- [Android Studio Ladybug (বা নতুন ভার্সন)](https://developer.android.com/studio)
- JDK 17
- Android SDK 36 (Target SDK)

### প্রজেক্ট সেটআপ steps:

1. **রিপোজিটরি ক্লোন করুন:**
   ```bash
   git clone https.github.com/your-username/PersonalNote-App.git
   cd PersonalNote-App
   ```

2. **Android Studio-তে ওপেন করুন:**
   - Android Studio চালু করে `Open` ক্লিক করুন এবং প্রজেক্ট ফোল্ডারটি সিলেক্ট করুন।

3. **Gradle Sync সম্পন্ন করুন:**
   - প্রজেক্ট লোড হওয়ার পর Gradle Sync সম্পন্ন হতে দিন।

4. **Signing Configurations (ঐচ্ছিক/রিলিজ বিল্ডের জন্য):**
   - আপনার রিজিওনে রিলিজ বিল্ডের জন্য একটি `key.properties` ফাইল প্রজেক্টের রুট ফোল্ডারে যুক্ত করুন:
     ```properties
     storeFile=Personal-Note.jks
     storePassword=your_store_password
     keyAlias=your_key_alias
     keyPassword=your_key_password
     ```

5. **রান করুন:**
   - ডিভাইস অথবা এমুলেটর সিলেক্ট করে **Run (Shift + F10)** বাটনে চাপুন।

---

## 📜 রিলিজ ও লাইসেন্স (Release & License)

- **বর্তমান ভার্সন:** `v2.0`
- **ডেভেলপার:** Green
- **লাইসেন্স:** [MIT License](LICENSE) *(যদি প্রযোজ্য হয়)*

---

*নির্মিত **Personal Note** অ্যাপটি ব্যবহার করার জন্য ধন্যবাদ!* 💚
