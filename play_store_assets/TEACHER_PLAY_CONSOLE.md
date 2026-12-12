# O'qituvchi ilovasi: Play Console javoblari

Paket: `com.farzandimedu.teacher` · versionCode 4 · targetSdk 36 · tekshirilgan: 2026-12-01

> `PLAY_STORE_LISTING.md` ota-onalar ilovasi uchun. Uni bu ilovaga ko'chirmang: u yerda "crash logs" yig'iladi deyilgan, o'qituvchi ilovasi ularni yubormaydi.

## 1. App content (oddiy savollar)

| Bo'lim | Javob |
|---|---|
| Privacy policy | `https://farzandim-edu.uz/privacy` |
| Ads | **No** |
| App access | **All or some functionality is restricted**. Login, parol va inglizcha ko'rsatma: `test_data/teacher_demo/credentials.txt` |
| Target audience | Faqat **18 and over** |
| "Appeal to children" so'ralsa | **No** |
| News app | **No** |
| Government app | **No** (davlat idorasi nomidan chiqarilmasa) |
| Financial features | **My app doesn't provide any financial features** |
| Health | **My app does not have any health features** |
| Advertising ID | **No** (release manifestda `AD_ID` yo'q) |
| Foreground service turi so'ralsa | E'lon qilinadigan tur yo'q: `foregroundServiceType` belgilanmagan, ruxsat kutubxonadan (WorkManager) keladi |

## 2. Content rating

Kategoriya: **All other app types**. Email: `support@farzandim-edu.uz`

| Savol | Javob |
|---|---|
| Zo'ravonlik, qo'rquv, jinsiy mazmun, haqorat, giyohvandlik, qimor | **No** (hammasi) |
| Foydalanuvchilar o'zaro muloqot qiladimi yoki kontent almashadimi? | **Yes** (o'qituvchi va ota-ona izohlari, e'lonlar) |
| Joylashuv boshqalarga ko'rsatiladimi? | **No** |
| Shaxsiy ma'lumot uchinchi tomonga beriladimi? | **Yes** (Gemini, Telegram, Qorovul; siyosatning 6-bo'limi) |
| Ilova ichida raqamli xarid | **No** |
| Veb-brauzer yoki qidiruv tizimi | **No** |

## 3. Data safety

| Savol | Javob |
|---|---|
| Collect or share user data? | **Yes** |
| Encrypted in transit? | **Yes** (HTTPS, cleartext o'chirilgan) |
| Account creation | **My app does not allow users to create an account** |
| Tashqarida ochilgan hisob bilan kirish mumkinmi? | **Yes**, employment / enterprise account (hisobni maktab ochadi) |
| Ma'lumotni o'chirishni so'rash mumkinmi? | **Yes** |
| Delete data URL | `https://farzandim-edu.uz/privacy/#en-delete` |
| Independent security review | **No** |

### Belgilanadigan turlar

Hammasida ephemeral: **No**.

| Tur | Collected | Shared | Majburiymi | Maqsad | Nima |
|---|---|---|---|---|---|
| Personal info: **Name** | ✓ | ✓ | Required | App functionality, Account management | o'qituvchi, o'quvchi, vasiy F.I.Sh |
| Personal info: **User IDs** | ✓ | – | Required | App functionality, Account management | hisob ID, pasport / metrika raqami |
| Personal info: **Phone number** | ✓ | – | Required | App functionality, Account management | login va vasiy telefoni |
| Personal info: **Other info** | ✓ | ✓ | Required | App functionality | tug'ilgan sana, baho, davomat, xulq |
| Messages: **Other in-app messages** | ✓ | ✓ | Optional | App functionality | baho va taomnoma izohlari |
| App activity: **Other user-generated content** | ✓ | ✓ | Optional | App functionality | e'lon, so'rovnoma, mavzu, uy vazifasi |
| App activity: **App interactions** | ✓ | – | Required | App functionality; Fraud prevention, security, and compliance | o'qildi belgilari, o'zgarishlar jurnali |

**Shared uchun maqsad:** App functionality.

Sabab: server Gemini'ga ism, baho va izohlarni, Telegram'ga e'lon matnini, Qorovul'ga ism va sinfni yuborishi mumkin. Ular Google'ning "service provider" istisnosiga kirishi shartnomaga bog'liq, shuning uchun ehtiyotkor javob tanlangan.

### Belgilanmaydigan turlar

Location, Email, Address, Financial info, Health and fitness, Photos and videos, Audio, Files and docs, Calendar, Contacts, Web browsing, Crash logs, Diagnostics, Device or other IDs.

- Crash fayli faqat telefonda qoladi, serverga yuborilmaydi.
- Manzil va vasiy emaili ilovada kiritilmaydi.
- Rasm yuklash yo'q, ilova faqat tayyor rasm havolasini ko'rsatadi.
- Barmoq izi faqat Android tomonida tekshiriladi.

## 4. Store listing

- **App name:** `Farzandim: O'qituvchi portali`
- **Category:** Education · **Email:** `support@farzandim-edu.uz` · **Website:** `https://farzandim-edu.uz`
- **Short description (uz):** `Elektron jurnal, davomat, dars jadvali va ota-onalar bilan aloqa. Oflayn ham.`
- **Short description (en):** `School journal for teachers: grades, attendance and timetable, even offline.`

**Full description (uz):**
```
Farzandim: O'qituvchi portali maktab o'qituvchilari va sinf rahbarlari uchun elektron jurnal.

JURNAL VA DAVOMAT
• Baho, davomat va xulqni telefondan kiritish
• Internetsiz ishlash: yozuvlar tarmoq paydo bo'lganda yuboriladi
• Bir katakka ikki xil baho kiritilsa, qaysi biri qolishini o'zingiz tanlaysiz

DARS JADVALI VA ISH REJA
• Dars jadvali va bugungi darslar
• Dars mavzulari va ish reja

SINF RAHBARI UCHUN
• O'quvchilar va vasiylar ro'yxati
• E'lonlar va so'rovnomalar
• Jurnal va ijtimoiy pasportni Excel'da yuklab olish

OTA-ONALAR BILAN ALOQA
• Baho va taomnoma bo'yicha izohlarga javob berish

YANA
• To'garaklar va kitobxonlik

XAVFSIZLIK
• PIN-kod va ixtiyoriy barmoq izi bilan kirish
• Reklama yo'q

Ilovadan foydalanish uchun maktabingiz bergan hisob kerak.
```

**Full description (en):**
```
Farzandim: Teacher Portal is an electronic journal for school teachers and class teachers.

JOURNAL AND ATTENDANCE
• Enter grades, attendance and behaviour from your phone
• Work offline: entries are sent when you are back online
• If two different grades were entered in one cell, you choose which one to keep

TIMETABLE AND LESSON PLANS
• Timetable and today's lessons
• Lesson topics and plans

FOR CLASS TEACHERS
• Student and guardian lists
• Announcements and polls
• Excel export of the journal and the class social passport

CONTACT WITH PARENTS
• Reply to comments on grades and the school menu

ALSO
• Clubs and reading assignments

SECURITY
• PIN and optional fingerprint sign-in
• No ads

An account issued by your school is required.
```

**Grafika:** ikonka `teacher_icon_512x512.png` va banner `teacher/feature_graphic_1024x500.png` tayyor. Skrinshotlar `teacher/screenshot_1..6.png` (1080x1920): maketdan chizilgan, Compose kodiga moslangan, telefondan olinmagan. Yangilash: `python teacher/src/screens.py`, keyin `python teacher/src/make.py`. Telefondan olingan rasmlar bo'lsa, `raw/` dagilarni almashtirib faqat `make.py` ni ishga tushiring. Papkadagi `feature_graphic_1024x500.png` va `screenshot_1..5.png` ota-onalar ilovasiniki, bu yerga yuklamang.

## 5. Production access anketasi (yopiq testdan keyin)

`[...]` o'rniga haqiqiy ma'lumotni yozing. Testda bo'lmagan narsani yozmang.

**How easy was it to recruit testers?** Haqiqatga mos variantni tanlang.

**Describe the engagement you received from testers**
```
[N] teachers from [school] used the app for [N] days during normal lessons. They used [sign-in, grades, attendance, timetable, offline sync]. Compared with expected production use, their usage was [similar / different because ...]. Not tested much: [feature].
```

**Summary of feedback and how you collected it**
```
Feedback was collected through [Telegram group / calls / in person]. Testers liked [X]. They reported [problem 1] and [problem 2], and asked for [request].
```

**Who is the intended audience?**
```
Adult school staff in Uzbekistan: subject teachers and class teachers at schools that use the Farzandim electronic journal. Accounts are issued by the school and there is no public sign-up. The app is not intended for children.
```

**How does your app provide value to users?**
```
Teachers enter grades, attendance and behaviour from a phone, even without internet. The app also has the timetable, lesson plans, announcements and replies to parents' comments, and it alerts teachers to entries not yet sent.
```

**Expected installs in the first year:** maktablardagi o'qituvchilar soniga qarab. Tizimda hozir 4 ta maktab yozuvi bor (biri test), shuning uchun eng kichik oraliqlardan biri.

**What changes did you make based on your closed test?**
```
Based on feedback we [change 1: what was reported, what we fixed] and [change 2]. These changes are in version code [N].
```

**How did you decide that your app is ready for production?**
```
Testers completed [sign in, enter grades and attendance, work offline and sync] on [N] devices. [N] reported issues were fixed. Android vitals shows [crash status] as of [date]. Support is available at support@farzandim-edu.uz.
```
