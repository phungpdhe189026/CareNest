# 05 · Từ cảm biến trên ESP32 đến biểu đồ trên CareNest

[Mục lục](README.md) · [Cách chạy](#cach-chay) · [Đọc mã Arduino](#arduino) · [Xử lý trên máy chủ](#server) · [Hiển thị trên web](#hien-thi) · [Tìm lỗi](#tim-loi)

**Một lần đo đi qua hai yêu cầu HTTP riêng.** Giả sử đồng hồ tính được 75 nhịp/phút và SpO₂ 98%. ESP32 gửi hai số này cho CareNest bằng `POST`. Trình duyệt dùng `GET` để hỏi CareNest về người đang được theo dõi. Khi nhận được câu trả lời, JavaScript thay số trên màn hình và vẽ lại biểu đồ. Đóng trang web chỉ dừng việc hỏi dữ liệu của tab đó. Đồng hồ vẫn có thể gửi số đo.

```mermaid
sequenceDiagram
    participant D as ESP32 và MAX30102
    participant S as CareNest trên Tomcat
    participant M as MySQL
    participant W as Trang đồng hồ
    D->>D: Đọc ánh sáng đỏ và hồng ngoại, tính 75 bpm và 98%
    D->>S: POST /api/iot-telemetry
    S->>M: Tìm hồ sơ theo deviceCode và kiểm tra cảnh báo
    M-->>S: Trả về hồ sơ đã ghép
    opt Đến lúc lưu hoặc có sự kiện cần lưu
        S->>M: Ghi mẫu vào DeviceTelemetry
    end
    S->>S: Cập nhật bộ nhớ đệm theo recipientId
    S-->>D: Trả ok, persistedToDb và alertActive
    loop Trang người cao tuổi đang mở, mỗi 3 giây
        W->>S: GET /elderly/smartwatch?format=json
        S->>M: Đọc các mẫu đã lưu theo hồ sơ
        S->>S: Ghép với mẫu trong bộ nhớ và loại trùng
        S-->>W: Trả latestTelemetry và recentTelemetry
        W->>W: Cập nhật hai chỉ số, bảng và biểu đồ nhịp tim
    end
```

<a id="cach-chay"></a>

## 1. Làm sao để thấy số trên web?

1. **Kiểm tra địa chỉ CareNest.** Chạy ứng dụng trên Tomcat với MySQL đã cấu hình. [Phần cấu hình của đồng hồ](../../iot/AnTamCare_Watch/AnTamCare_Watch.ino#L8) đang dùng cổng `9999` và đường dẫn `/CareNest`. Dùng `ipconfig` trên máy chạy Tomcat để tìm IPv4 của mạng mà ESP32 có thể truy cập. Đặt `SERVER_URL` theo mẫu `http://<IPv4-máy-chạy-Tomcat>:9999/CareNest/api/iot-telemetry`. Thay cổng và đường dẫn nếu triển khai khác. Trên ESP32, `localhost` trỏ về chính bo mạch.
2. **Thử đường mạng.** Dùng điện thoại cùng Wi-Fi với ESP32 mở địa chỉ trên. [Hàm doGet()](../../src/main/java/com/carenest/health/controller/IotTelemetryServlet.java#L29) trả `{"status":"ready","endpoint":"/api/iot-telemetry","method":"POST"}`. Kết quả này chỉ xác nhận truy cập được servlet. Cần thử gửi số đo để kiểm tra cả MySQL và việc ghép hồ sơ.
3. **Ghép đúng mã.** Đăng nhập vai trò **Người cao tuổi**, vào `/CareNest/elderly/smartwatch` → [Kết nối đồng hồ sức khỏe](../../src/main/webapp/WEB-INF/views/elderly/smartwatch.jsp#L200) → nhập **`ANTAM-ESP32-01`** → **Lưu & Kết nối**. Đây là [DEVICE_CODE trong sketch](../../iot/AnTamCare_Watch/AnTamCare_Watch.ino#L13). `ANTAM-01` trên form chỉ là ví dụ. Với hồ sơ phụ thuộc chưa có tài khoản người cao tuổi, người giám hộ vào [Gia đình → Giám sát Smartwatch](../../src/main/webapp/WEB-INF/views/family/sos.jsp#L220) tại `/CareNest/family/sos` và bấm **Lưu mã** trên đúng hồ sơ.
4. **Nạp chương trình và đo.** Cấu hình Wi-Fi trong file `.ino`, chọn đúng bo ESP32 và cổng trong Arduino IDE, nạp chương trình. Mở Serial Monitor ở **115200 baud**. Khi thấy `WiFi=OK`, đặt ngón tay lên cảm biến và chờ dòng `[HTTP 200]` kèm `"ok":true`. Nếu đổi `DEVICE_CODE`, hãy nạp lại chương trình và sửa mã trên web cho khớp.
5. **Đối chiếu kết quả.** Trên trang người cao tuổi, kiểm tra thời gian cập nhật, hai ô chỉ số và phần **Biểu đồ & Lịch sử đo gần đây**. Mở **F12 → Network**, lọc `format=json` và xem **Response** để so `latestTelemetry.heartRate`, `latestTelemetry.spo2` với màn hình.

**Mã nào nối đồng hồ với người đeo?** Khi lưu, [ElderlyViewController](../../src/main/java/com/carenest/health/controller/ElderlyViewController.java#L64) gọi [bindSmartwatchForElderly()](../../src/main/java/com/carenest/health/service/TelemetrySosService.java#L91). Hệ thống kiểm tra mã có bị hồ sơ khác sử dụng rồi [lưu vào CareRecipients.smartwatch_device_code](../../src/main/java/com/carenest/health/dao/TelemetrySosDAO.java#L175). Mỗi máy cần mã riêng. [Luồng giao hàng](04-danh-gia-mua-thiet-bi.md#L56) hiện chưa tự ghép mã kho như `DEV00001` với hồ sơ người đeo.

<a id="arduino"></a>

## 2. ESP32 tính và gửi những gì?

[setup()](../../iot/AnTamCare_Watch/AnTamCare_Watch.ino#L155) chạy một lần khi khởi động. ESP32 mở Serial, đặt chân nút SOS là GPIO 4, còi là GPIO 18, dùng I²C qua GPIO 21 và 22 cho OLED và GY-MAX30102, rồi khởi tạo các thiết bị và Wi-Fi. Sau đó [loop()](../../iot/AnTamCare_Watch/AnTamCare_Watch.ino#L193) chạy lặp lại.

| Bước trong `loop()` | Cách xử lý |
|---|---|
| [Nhận biết ngón tay](../../iot/AnTamCare_Watch/AnTamCare_Watch.ino#L197) | Đọc mẫu đỏ và hồng ngoại. Khi `irValue > 50000`, dùng 20 mẫu đầu để ổn định tín hiệu. Khi nhấc tay, [resetMeasurements()](../../iot/AnTamCare_Watch/AnTamCare_Watch.ino#L66) đặt lại các giá trị đo trên mạch. |
| [Tính nhịp tim](../../iot/AnTamCare_Watch/AnTamCare_Watch.ino#L220) | Lọc tín hiệu hồng ngoại, tìm các lần vượt ngưỡng và chấp nhận khoảng cách `delta` từ 330 đến 1.500 ms. Ví dụ hai nhịp cách nhau 800 ms cho `60000 / 800 = 75` nhịp/phút. `beatAvg` là trung bình nguyên của tối đa 4 giá trị BPM hợp lệ gần nhất. |
| [Ước tính SpO₂](../../iot/AnTamCare_Watch/AnTamCare_Watch.ino#L251) | Sau mỗi 50 mẫu, tính tỉ lệ `r` giữa dao động đã chuẩn hóa của hai kênh đỏ và hồng ngoại. Công thức trong sketch là `round(110 - 25 × r)`. Chỉ cập nhật `spo2Value` khi tín hiệu đạt điều kiện và kết quả trong khoảng 80–100. Nếu chưa tính được lần nào, giá trị vẫn là 0. |
| [Gửi định kỳ](../../iot/AnTamCare_Watch/AnTamCare_Watch.ino#L288) | Cần `beatAvg > 0`, `rateCount >= 3` và đã qua ít nhất 3.000 ms kể từ mốc gửi trước. Mạch đợi hàm gửi kết thúc rồi mới đặt lại mốc, nên khoảng cách thực tế có thể dài hơn 3 giây. |
| [Cập nhật OLED và Serial](../../iot/AnTamCare_Watch/AnTamCare_Watch.ino#L294) | Cập nhật khoảng 800 ms một lần hoặc khi trạng thái nút SOS thay đổi. OLED có thể hiện số trước web và vẫn hoạt động khi mất Wi-Fi. |

[postTelemetryToCareNest()](../../iot/AnTamCare_Watch/AnTamCare_Watch.ino#L101) ghép mã máy, `beatAvg`, `spo2Value` và trạng thái SOS thành JSON, đặt `Content-Type: application/json` rồi gọi `http.POST(payload)`. Với số đo trên, gói gửi tự động có nội dung như sau.

```json
{
  "deviceCode": "ANTAM-ESP32-01",
  "heartRate": 75,
  "spo2": 98,
  "sos": false
}
```

[Nhấn SOS](../../iot/AnTamCare_Watch/AnTamCare_Watch.ino#L277) làm còi kêu và gọi ngay hàm gửi với `sos=true`, kể cả khi chưa đủ 3 nhịp. `sosLatchSent` giới hạn một lần gửi SOS cho mỗi lần nhấn giữ. Khi mất Wi-Fi, hàm gửi thoát sau bước kiểm tra kết nối. Sketch chưa lưu hàng đợi để gửi bù, nên tiếng còi tại chỗ chưa xác nhận máy chủ đã nhận SOS.

<a id="server"></a>

## 3. CareNest nhận và lưu mẫu như thế nào?

1. [IotTelemetryServlet.doPost()](../../src/main/java/com/carenest/health/controller/IotTelemetryServlet.java#L39) đọc JSON và gọi [TelemetrySosService.ingestTelemetry()](../../src/main/java/com/carenest/health/service/TelemetrySosService.java#L230). Bộ lọc [AuthFilter](../../src/main/java/com/carenest/common/filter/AuthFilter.java#L30) cho phép đồng hồ gửi mà không cần phiên đăng nhập. Hai trang xem dữ liệu yêu cầu đăng nhập đúng vai trò.
2. Service chuẩn hóa mã, kiểm tra các giá trị rồi [tìm hồ sơ chưa bị khóa theo mã đồng hồ](../../src/main/java/com/carenest/health/dao/TelemetrySosDAO.java#L121). Từ đây, `recipientId` xác định số đo thuộc về ai. Nếu không tìm được hồ sơ, máy chủ trả [HTTP 404 với UNBOUND](../../src/main/java/com/carenest/health/service/TelemetrySosService.java#L847).
3. Với số đo hợp lệ có nhịp tim dương, CareNest [giữ tối đa 20 mẫu gần nhất trong RAM cho từng hồ sơ](../../src/main/java/com/carenest/health/dao/TelemetryLiveCache.java#L140). SpO₂ bằng 0 được coi là thiếu dữ liệu. Giao diện hiện `--` ở ô SpO₂ và vẫn hiện nhịp tim.
4. [Quyết định ghi MySQL](../../src/main/java/com/carenest/health/service/TelemetrySosService.java#L265) phụ thuộc vào thời gian và loại sự kiện. Với chuỗi số đo bình thường, máy chủ ghi mẫu đầu rồi ghi mẫu kế tiếp khi đã qua ít nhất 30 giây kể từ lần ghi trước. Mẫu bất thường hoặc sự kiện mở, tự đóng cảnh báo có thể được lưu sớm hơn. [Lệnh INSERT](../../src/main/java/com/carenest/health/dao/TelemetrySosDAO.java#L240) ghi vào [DeviceTelemetry](../../database/schema.sql#L552) khi có nhịp tim dương.

**Vì sao web hiện 75 nhưng MySQL vẫn là 73?** Giả sử đây là hai gói đầu tiên của cùng một hồ sơ và cả hai đều nằm trong ngưỡng cấu hình.

| Thời điểm máy chủ nhận | Nhịp tim | SpO₂ | `persistedToDb` | Kết quả nếu web hỏi ngay sau đó |
|---|---:|---:|---|---|
| 10:00:00, mẫu đầu | 73 | Chưa có | `true` | 73 và `--`, bảng có 1 dòng |
| 10:00:03 | 75 | 98% | `false` | 75 và 98%, bảng có 2 dòng, MySQL vẫn chỉ có mẫu 73 |

Cờ `persistedToDb=false` đi cùng `ok=true` cho biết CareNest đã nhận gói nhưng chưa ghi thêm dòng số đo. Khởi động lại ứng dụng sẽ làm mất các mẫu chỉ có trong RAM.

### Nhánh cảnh báo

[Service đánh giá từng gói](../../src/main/java/com/carenest/health/service/TelemetrySosService.java#L278) theo [ngưỡng của hồ sơ](../../src/main/java/com/carenest/health/service/VitalThresholdPolicy.java#L43). Khi bật giám sát và chưa có cảnh báo mở, hệ thống xét chuỗi mẫu bất thường. [Số mẫu cần đạt](../../src/main/java/com/carenest/health/dao/TelemetryLiveCache.java#L26) là 3 nếu mẫu hiện tại ở mức thông thường hoặc 2 nếu mẫu hiện tại ở mức nghiêm trọng. Đây là bộ đếm các **gói gửi lên máy chủ**, độc lập với điều kiện thu đủ 3 nhịp trên ESP32.

Nút SOS có thể mở cảnh báo ngay dù chưa có nhịp tim. [Cảnh báo mới](../../src/main/java/com/carenest/health/service/TelemetrySosService.java#L740) chờ người cao tuổi xác nhận nếu họ có tài khoản, hoặc chuyển đến gia đình với hồ sơ phụ thuộc. [Khi quá hạn](../../src/main/java/com/carenest/health/service/TelemetrySosService.java#L695), hệ thống chuyển tiếp đến gia đình rồi Staff, hoặc đến thẳng Staff nếu thiếu người giám hộ. [ESP32 đọc `alertActive` trong phản hồi](../../iot/AnTamCare_Watch/AnTamCare_Watch.ino#L130) để đổi màn hình OLED và báo còi khi phát hiện cảnh báo mới trong lần gửi tự động.

<a id="hien-thi"></a>

## 4. Từ JSON đến hai ô số và biểu đồ

Khi mở trang lần đầu, [ElderlyViewController.doGet()](../../src/main/java/com/carenest/health/controller/ElderlyViewController.java#L32) lấy người dùng từ phiên đăng nhập, nạp `overview` và chuyển sang [smartwatch.jsp](../../src/main/webapp/WEB-INF/views/elderly/smartwatch.jsp#L136) để tạo HTML. Khi có `?format=json`, cùng controller trả đối tượng đó dưới dạng JSON.

[populateRecipientDashboard()](../../src/main/java/com/carenest/health/service/TelemetrySosService.java#L789) lấy [lịch sử theo recipient_id](../../src/main/java/com/carenest/health/dao/TelemetrySosDAO.java#L255), [ưu tiên mẫu trong RAM và loại bản ghi trùng theo telemetryId](../../src/main/java/com/carenest/health/dao/TelemetryLiveCache.java#L219). Danh sách kết quả là `recentTelemetry`. Phần tử đầu tiên là `latestTelemetry`.

Đoạn dưới đây rút gọn [pollTelemetry()](../../src/main/webapp/WEB-INF/views/elderly/smartwatch.jsp#L488) để minh họa một lần cập nhật. Trang đã có sẵn hàm này. `fetch` gửi yêu cầu, `response.json()` chuyển câu trả lời thành đối tượng JavaScript, còn `textContent` thay phần chữ trong hai thẻ HTML.

```js
async function hienThiMotLan() {
  const response = await fetch('/CareNest/elderly/smartwatch?format=json');
  if (!response.ok) return;
  const data = await response.json();
  const latest = data.latestTelemetry;
  document.getElementById('liveHrValue').textContent = latest?.heartRate ?? '--';
  document.getElementById('liveSpo2Value').textContent = latest?.spo2 ?? '--';
  renderSparkline(data.recentTelemetry ?? []);
}
```

Với gói đo thứ hai ở ví dụ trên, hai thẻ hiện **75** và **98**. Hàm `renderSparkline()` nhận cả hai mẫu và nối hai điểm nhịp tim **73 → 75**.

| Thành phần trên trang người cao tuổi | Dữ liệu dùng để cập nhật |
|---|---|
| [Hai ô số và thời gian](../../src/main/webapp/WEB-INF/views/elderly/smartwatch.jsp#L499) | `latestTelemetry.heartRate` → `liveHrValue`, `latestTelemetry.spo2` → `liveSpo2Value`, `recordedAt` → `liveRecordedAt`. |
| [Số lần đo và bảng lịch sử](../../src/main/webapp/WEB-INF/views/elderly/smartwatch.jsp#L549) | `recentTelemetry.length` và các dòng thời gian, nhịp tim, SpO₂. Số đếm tối đa là 20, kể cả khi đã đo nhiều hơn. |
| [Biểu đồ SVG](../../src/main/webapp/WEB-INF/views/elderly/smartwatch.jsp#L417) | `renderSparkline()` đảo danh sách để vẽ nhịp tim từ cũ đến mới. Mỗi điểm biểu diễn một gói đo, các điểm cách đều theo thứ tự mẫu. SpO₂ xuất hiện trong ô số và bảng. |
| [Trạng thái kết nối](../../src/main/webapp/WEB-INF/views/elderly/smartwatch.jsp#L536) | `deviceOnline` dựa trên cửa sổ 60 giây của mẫu gần nhất. Khi nhấc tay, dữ liệu cũ có thể còn hiển thị. Hãy xem giờ cập nhật để biết số đo mới đến đâu. |

**Đọc đúng biểu đồ.** Hai đường đứt nét “Cao nhất” và “Thấp nhất” lấy từ ngưỡng cấu hình `MAX_HR` và `MIN_HR`. Ví dụ, với hai mẫu 73 và 75, giá trị đo thấp nhất là 73, cao nhất là 75, trung bình là 74. Đường ngưỡng vẫn có thể ở 50 và 110. Trang này chưa tính các thống kê theo ngày. Nếu cần tính trung bình của các điểm đang nhìn thấy, dùng chính `recentTelemetry`. Tính từ MySQL có thể cho kết quả khác vì máy chủ chỉ lưu một phần số đo bình thường.

| Trang | Yêu cầu khi trang đang mở | Cách cập nhật |
|---|---|---|
| Người cao tuổi | [GET /elderly/smartwatch?format=json](../../src/main/webapp/WEB-INF/views/elderly/smartwatch.jsp#L398) | [Gọi ngay khi trang sẵn sàng, sau đó mỗi 3 giây](../../src/main/webapp/WEB-INF/views/elderly/smartwatch.jsp#L579). |
| Gia đình | [GET /family/sos?format=json](../../src/main/java/com/carenest/health/controller/FamilySosController.java#L38) | [Mỗi 4 giây](../../src/main/webapp/WEB-INF/views/family/sos.jsp#L340), duyệt `overviews`, tìm thẻ theo `recipientId` rồi cập nhật nhịp tim, SpO₂ và thời gian. |

Hai bộ hẹn giờ gửi và đọc chạy độc lập. Nếu gói mới đến ngay sau khi trang vừa hỏi, phải chờ lượt hỏi tiếp theo mới thấy số mới.

<a id="tim-loi"></a>

## 5. Khi OLED có số mà web chưa đổi

| Quan sát | Kiểm tra tiếp |
|---|---|
| Serial có BPM nhưng chưa có dòng HTTP | Kiểm tra `WiFi=OK`, đặt ngón tay ổn định để có ít nhất 3 giá trị BPM hợp lệ và chờ đủ thời gian gửi. |
| `[HTTP LOI]` hoặc 404 trả trang HTML | Kiểm tra IPv4 máy chạy Tomcat, mạng Wi-Fi, cổng, đường dẫn ứng dụng và khả năng truy cập từ thiết bị cùng mạng. |
| HTTP 404 kèm `"alertStatus":"UNBOUND"` | Đối chiếu mã đã nạp lên ESP32 với mã đã lưu trên hồ sơ, kiểm tra hồ sơ có bị khóa hay không. |
| HTTP 400 | Kiểm tra JSON, mã máy và các chỉ số. Gói thường cần nhịp tim lớn hơn 0 và tối đa 250. SpO₂ nếu gửi phải nằm trong khoảng 0–100. |
| HTTP 500 kèm lỗi lưu dữ liệu | Xem log Tomcat, kết nối MySQL và các bảng `CareRecipients`, `DeviceTelemetry`, `SOSAlerts`. |
| HTTP 200, `ok=true` nhưng web chưa đổi | So `recipientId` của phản hồi trên Serial với hồ sơ đang xem. Kiểm tra yêu cầu `?format=json` có trả JSON hay chuyển về trang đăng nhập. So thời gian `recordedAt` để phân biệt số đo cũ với hai lần đo cùng giá trị. |

**Phạm vi kiểm tra.** Đã đọc mã tại `27e1df2`, chạy thử service Java với lớp truy cập dữ liệu giả lập và dùng JSON trả về để thử JavaScript của hai trang trong môi trường mô phỏng trình duyệt. Các số 73, 75 và 98% là dữ liệu minh họa. Chưa thử trên mạch thật hoặc chạy trọn luồng qua Tomcat và MySQL.
