# PikoSMS Gateway — pilot v1.0
Android Studio gerekmez. GitHub'da özel depo oluştur, ZIP'i aç, içindeki dosyaları (gizli .github klasörü dahil) deponun köküne yükle. Actions > PikoSMS APK > Run workflow. Başarılı olursa Artifacts > PikoSMS-Gateway indir, ZIP içindeki app-debug.apk dosyasını telefona yükle. Debug imzası test içindir; kalıcı dağıtım için kendi release anahtarın gerekir.

## Sunucu (ayrı test kurulumu)
PHP 8.2 ve PDO SQLite gerekir. server/piko_gateway.php dosyasını public_html içine koy. Örnek config dosyasını public_html dışına piko_gateway_config.php adıyla koy; iki ayrı güçlü rastgele token oluştur (ör. PHP bin2hex(random_bytes(32))). SQLite dosyası da web kökü dışında kalmalı. allowed_numbers listesine yalnızca belgeli izinli test numaralarını ekle. İzin geri çekildiğinde listeden çıkar ve bekleyen görevleri iptal et. Tokenları GitHub'a yükleme. Android uygulamasına cihaz tokenini gir. Panel tokeni farklıdır.

## Test
HTTPS endpoint'e POST JSON {"to":"905...","message":"Test"}, Authorization başlığına panel tokeni. HTTP 202 sadece kuyruğa kabul anlamına gelir. Telefonda görevi al, SMS uygulamasında aç, gönderimi kendin onayla ve görevi kapat. Görev kapatma teslimat kanıtı değildir. Uygulama kapanırsa claimed görev otomatik tekrar gönderilmez; operatör kontrolü gerekir.

## Sınırlar
Bu pilot manuel onaylıdır; arka planda otomatik gönderim, çift SIM yönetimi, otomatik başlangıç, teslimat raporu ve çoklu hesap desteği yoktur. Telefonun varsayılan SMS uygulaması SIM seçimini yönetir. Mevcut PikoSMS Traccar çağrısı Authorization ve to/message JSON ile uyumludur ancak mevcut panel HTTP 202'yi sent olarak işaretleyebildiği için canlı panelin gateway adresini henüz değiştirme. Önce durum eşlemesi ve hesap izolasyonu için panel entegrasyonu gerekir. Bu paket tek cihaz/tek hesap testidir. APK burada derlenmedi; GitHub Actions sonucu doğrulanmalıdır.
