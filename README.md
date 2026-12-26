<div align="center">

<img src="docs/icon.png" alt="أيقونة تطبيق ADR PRO" width="96" height="96">

# ADR PRO

**دمج سجلات ELE ADR Touch PRO.** التطبيق بياخد قراءات الانضغاط من ملفات CSV بتاعة ماكينة الـADR، ويدمجهم في شيت واحد نضيف، ويسيب ملفات الماكينة نفسها زي ما هي بالظبط.

[![أحدث إصدار](https://img.shields.io/github/v/release/Star-Dust-0/ADR-PRO-Logger?label=release&color=0c5e95)](https://github.com/Star-Dust-0/ADR-PRO-Logger/releases/latest)
[![الترخيص: MIT](https://img.shields.io/badge/license-MIT-0c5e95)](https://github.com/Star-Dust-0/ADR-PRO-Logger/blob/main/LICENSE)
[![المنصة](https://img.shields.io/badge/platform-Android%208.0%2B-0c5e95?logo=android&logoColor=white)](https://github.com/Star-Dust-0/ADR-PRO-Logger/releases/latest)

[التحميل](#التحميل) &nbsp;·&nbsp; [الشاشات](#الشاشات) &nbsp;·&nbsp; [المميزات](#المميزات) &nbsp;·&nbsp; [طريقة العمل](#طريقة-العمل) &nbsp;·&nbsp; [أسئلة متكررة](#أسئلة-متكررة)

</div>

---

## الشاشات

<table>
  <tr>
    <td align="center"><img src="docs/screenshots/pro-home.png" alt="شاشة ADR LOGER PRO جاهز للمزامنة" width="240"><br><sub><b>جاهز للمزامنة</b><br>ضغطة واحدة بتحمّل مجلد TESTS</sub></td>
    <td align="center"><img src="docs/screenshots/manual-import.png" alt="استيراد يدوي" width="240"><br><sub><b>استيراد يدوي</b><br>مجلد، أو كام ملف</sub></td>
    <td align="center"><img src="docs/screenshots/legacy-files.png" alt="ملفات CSV اليومية" width="240"><br><sub><b>الملفات اليومية</b><br>معاينة ومشاركة وتصدير</sub></td>
  </tr>
  <tr>
    <td align="center"><img src="docs/screenshots/pro-home-dark.png" alt="الوضع الغامق" width="240"><br><sub><b>الوضع الغامق</b><br>معمول لمعمل إضاءته خفيفة</sub></td>
    <td align="center"><img src="docs/screenshots/pro-home-ar.png" alt="العربي، من اليمين لليسار" width="240"><br><sub><b>عربي</b><br>التطبيق كله، من اليمين لليسار</sub></td>
    <td align="center"><sub>الشاشات معروضة بعرض موبايل 360dp.</sub></td>
  </tr>
</table>

## المميزات

| | |
| --- | --- |
| **مزامنة من الماكينة** | وصّل الماكينة بكابل USB OTG، واضغط مزامنة، والتطبيق يقرأ مجلد `TESTS` بدالك. المجلد المحفوظ بيفتح على حالة *جاهز للمزامنة*، فمش هتقابلك رسالة خطأ أول ما تفتح التطبيق. |
| **دمج مجلد TESTS** | اختار مجلد تاريخ، وكل ملف CSV جواه هيتقرأ، والخانة المختارة هتتستخرج، والدفعة هتتدمج في ملف واحد. دفعة من 146 ملف بتاخد ثواني. |
| **تصدير CSV يومي** | في وضع ADR LOGER شيتات النتائج اليومية بتظهر زي ما هي، جاهزة للمعاينة أو المشاركة أو التصدير، من غير خطوة دمج. |
| **قراءة فقط، بالتصميم** | التطبيق بيطلب من أندرويد صلاحية قراءة بس، وعمره ما بيكتب على درايف الماكينة، وبيَرفض يحفظ ملفات مدموجة عليها. سجلات الماكينة نفسها بتفضل زي ما هي. |
| **عربي وإنجليزي** | ترجمة كاملة في اللغتين، مع تخطيط من اليمين لليسار بيعكس الواجهة كلها. |
| **فاتح وغامق** | الوضعين بيتبعوا الموبايل، بكروت وتبويبات وأزرار Samsung One UI في كل واحد. |

## طريقة العمل

1. **وصّل** الماكينة بموبايلك بكابل USB OTG واستنى أندرويد يظهر الدرايف.
2. **اضغط مزامنة** على كارت الماكينة. التطبيق بيتأكد إن الدرايف متوصل ومقروء قبل ما يقرأ أي ملف.
3. **اختار مجلد تاريخ** (PRO) أو ملف يومي (LOGER). وضع PRO بيستخرج الخانة المطلوبة من كل ملف في الدفعة ويدمجهم.
4. **احفظ أو شارك.** النتائج بتتحفظ في المجلد اللي اخترته، والافتراضي `Documents/ADR LOG`، والدفعة بتتحفظ في السجل عشان تفتحها بعدين.

## التحميل

**[نزّل أحدث إصدار](https://github.com/Star-Dust-0/ADR-PRO-Logger/releases/latest)** من صفحة الإصدارات، ثبّت ملف `.apk`، والتطبيق من بعدها بيتحقق من التحديثات بنفسه.

**المتطلبات**

- أندرويد 8.0 (API 26) أو أحدث.
- وصلة USB OTG مدعومة لما تقرأ من الماكينة.
- ملفات CSV اللي بتطلعها مسارات ELE ADR المدعومة.

## أسئلة متكررة

<details>
<summary><b>التطبيق ممكن يبوّظ الملفات اللي على الماكينة؟</b></summary>

لا. التطبيق بيمسك صلاحية قراءة فقط على درايف الماكينة، وعمره ما بيعمل أو يغيّر اسم أو ينقل أو يمسح أي حاجة هناك، ومش هيقبل الدرايف ده مكان حفظ. وكمان بيتأكد إن الملف وقف عن النمو قبل ما يقراه، فالملف اللي الماكينة لسه بتكتب فيه بيتخطّى بدل ما يتقرأ نصّه.
</details>

<details>
<summary><b>أي خانة بيقرأها؟</b></summary>

`B9` افتراضيًا. تقدر تغيّر الخانة المطلوبة من الإعدادات، والدفعة كلها بتتقرأ تاني بالخانة الجديدة.
</details>

<details>
<summary><b>فين بتتحفظ الملفات المدموجة؟</b></summary>

`Documents/ADR LOG` إلا لو اخترت مجلد تاني من الإعدادات. الاختيار بيتحفظ، ودرايف الماكينة مش ممكن يختار.
</details>

<details>
<summary><b>محتاج اتصال بالإنترنت؟</b></summary>

للتحقق من التحديثات بس. الدمج والتصدير والسجل كلهم شغالين من غير إنترنت.
</details>

<details>
<summary><b>بيشتغل بالعربي؟</b></summary>

أيوه. غيّر لغة الموبايل للعربي والتطبيق بيتبعها، بتخطيط معكوس ولافتات عربية في كل مكان.
</details>

## الحقوق

- مكوّنات One UI من مكتبة [One UI Design](https://github.com/tribalfs/oneui-design) المفتوحة المصدر.
- مبني على AndroidX وJetpack وKotlin.

## الترخيص

ADR PRO منشور تحت [رخصة MIT](LICENSE). حقوق النشر (c) 2026 محمد النجار.

---

<div align="center">
<sub>تطوير <b>محمد النجار</b> · Brought to you by <a href="https://instinct.com">Instinct</a></sub>
</div>
