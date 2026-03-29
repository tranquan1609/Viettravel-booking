# Chi tiet cong viec & Controller tu hien tai den web day du

Tai lieu nay cap nhat theo tinh trang code hien tai, bo sung cac chuc nang con thieu de hoan thanh do an dat tour.

Ma nguon chinh:
- MVC: `demo/src/main/java/demoj2ee/demo/controller/web/`
- API tam: `demo/src/main/java/demoj2ee/demo/controller/api/`

---

## 1) Tong quan trang thai hien tai

### Da co
- Dang ky/dang nhap/dang xuat, profile, doi mat khau.
- Kham pha tour: tim theo ten, location, gia min/max, phan trang.
- Dat tour 3 buoc + ap promo + tao booking + tru slot.
- Huy booking + hoan slot.
- Review tour (1 user/1 tour) + diem trung binh.
- Admin CRUD co ban cho Location/Tour/Schedule.
- Bao ve `/admin/**` bang role `ADMIN` (session + interceptor).
- Nghiep vu diem co ban (cong diem khi dat, tru diem khi huy) + lich su diem tren profile.

### Chua day du de goi la "web hoan chinh"
- Quan ly booking toan he thong cho admin.
- Bang thong ke tong hop.
- Quan ly khuyen mai (CRUD + dieu kien su dung) tren admin.
- Gui mail xac nhan dat tour/huy tour.
- Goi y dia diem noi bat.
- Tich diem doi qua (reward redemption) day du.
- Lich trinh chi tiet theo ngay cua tour.
- Chuc nang dac biet: pass ve, xem truoc dia diem den.

---

## 2) Bang chuc nang theo yeu cau va trang thai

| Chuc nang | Trang thai | Ghi chu |
|-----------|------------|---------|
| Dang ky / Dang nhap | Da co | BCrypt + session |
| Quan ly tour | Da co co ban | Can bo sung upload/quan ly media |
| Quan ly dia diem | Da co co ban | Can bo sung media/noi bat |
| Quan ly lich khoi hanh | Da co co ban | Chua co workflow lich trinh chi tiet |
| Dat tour / Huy tour | Da co | Da co chong overbooking |
| Quan ly dat tour (admin) | Thieu | Can man hinh admin booking |
| Danh gia tour | Da co | Co diem TB |
| Tim kiem tour | Da co | keyword/location/gia/paging |
| Bang thong ke | Thieu | Can dashboard |
| Quan ly khuyen mai | Thieu | Mới ap dung promo neu da co data |
| Mail xac nhan | Thieu | Chua co email service |
| Goi y dia diem noi bat | Thieu | Chua co logic ranking |
| Tich diem doi qua | Thieu 1 phan | Da co earn/refund, chua co redeem |
| Lich trinh | Thieu | Chua co itinerary theo ngay |
| Pass ve | Thieu | Chua co ma ve/QR/chuyen nhuong |
| Xem truoc dia diem den | De sau | Chuc nang dac biet |

---

## 3) Mo ta chi tiet cac chuc nang con thieu (lam gi?)

## 3.1 Quan ly dat tour (Admin Booking Management)

**Chuc nang lam gi**
- Admin xem tat ca booking theo bo loc: trang thai, ngay dat, tour, user.
- Admin xem chi tiet booking (thong tin user, lich, gia, promo, note).
- Admin duyet/tu choi/huy booking theo quy tac.

**Du lieu lien quan**
- `Booking`, `User`, `Schedule`, `Tour`, `Promotion`.

**Controller de them**
- `AdminBookingWebController` (khuyen nghi tach rieng).

**URL du kien**
- `GET /admin/bookings`
- `GET /admin/bookings/{id}`
- `POST /admin/bookings/{id}/status`

---

## 3.2 Bang thong ke (Dashboard)

**Chuc nang lam gi**
- Tong doanh thu theo ngay/thang.
- So booking theo trang thai.
- Top tour ban chay.
- Tong user moi theo thang.

**Du lieu lien quan**
- `Booking`, `Tour`, `User`, `Payment` (neu co), `Review`.

**Controller de them**
- `AdminReportWebController` hoac mo rong `AdminWebController`.

**URL du kien**
- `GET /admin/reports`
- `GET /admin/reports/revenue`
- `GET /admin/reports/top-tours`

---

## 3.3 Quan ly khuyen mai (Promotion Management)

**Chuc nang lam gi**
- Tao/sua/xoa ma khuyen mai.
- Cau hinh dieu kien: han dung, min order, max usages, loai giam (%/fixed), tour ap dung.
- Hien thi danh sach ma con han/het han.

**Du lieu lien quan**
- `Promotion`, `Tour`, `Booking`.

**Controller de them**
- `AdminPromotionWebController`.

**URL du kien**
- `GET /admin/promotions`
- `POST /admin/promotions`
- `POST /admin/promotions/{id}/update`
- `POST /admin/promotions/{id}/delete`

---

## 3.4 Mail xac nhan

**Chuc nang lam gi**
- Gui email sau khi dat tour thanh cong (ma don, tong tien, lich khoi hanh).
- Gui email khi huy don/doi trang thai booking.

**Du lieu lien quan**
- `User.email`, `Booking`.

**Thanh phan can them**
- `MailService`, template email (`resources/templates/mail/*.html`), cau hinh SMTP.

**Noi goi**
- Trong `BookingFlowWebController.submit(...)`.
- Trong `MyBookingWebController.cancel(...)` hoac admin update status.

---

## 3.5 Goi y dia diem noi bat

**Chuc nang lam gi**
- Hien thi danh sach dia diem noi bat tren trang chu/tour.
- Tieu chi co the la: nhieu booking nhat, diem review cao, moi nhat.

**Du lieu lien quan**
- `Location`, `Tour`, `Booking`, `Review`.

**Controller de them/sua**
- Mo rong `WebHomeController` + `TourCatalogWebController`.

**URL du kien**
- `GET /` (nhung card noi bat)
- `GET /tours?featured=1` (tuy chon)

---

## 3.6 Tich diem doi qua (Reward Redemption)

**Chuc nang lam gi**
- User doi diem lay qua.
- Giam diem user, ghi `PointsHistory` loai `REDEEM`.
- Tao `RewardRedemption` de theo doi trang thai doi qua.

**Du lieu lien quan**
- `Gift`, `RewardRedemption`, `PointsHistory`, `User`.

**Controller de them**
- `RewardWebController` (user)
- `AdminRewardWebController` (admin duyet/quan ly)

**URL du kien**
- `GET /me/rewards`
- `POST /me/rewards/redeem`
- `GET /admin/rewards/redemptions`
- `POST /admin/rewards/redemptions/{id}/status`

---

## 3.7 Lich trinh (Itinerary)

**Chuc nang lam gi**
- Moi tour co lich trinh theo ngay (ngay 1, ngay 2, ...), diem dung, mo ta.
- Hien thi o `tours/detail`.

**Du lieu lien quan**
- Can them entity moi: `ItineraryDay` (tour_id, day_no, title, content).

**Controller de them/sua**
- Mo rong `AdminTourWebController` va `TourCatalogWebController`.

**URL du kien**
- `POST /admin/tours/{id}/itinerary`
- `GET /tours/{id}` (render lich trinh)

---

## 3.8 Pass ve & Khu pass ve (chuc nang dac biet)

**Chuc nang lam gi**
- Tao ma pass cho booking da xac nhan / hoan thanh (xem ve).
- Dang ban lai booking (CONFIRMED, chua qua ngay khoi hanh) len khu pass ve; gia niem yet toi da 70% × phan `finalPrice` tuong ung so ve (neu pass it hon `partySize` thi **tach don**: don moi cho phan ban, don goc giam so ve va tien theo ty le).
- Mua pass tren cho: thanh toan bang vi noi bo (`User.walletBalance`), chuyen quyen `Booking.user` va `TicketPass.owner` cho nguoi mua.

**Du lieu lien quan**
- `TicketPass`, `TicketPassListing`, `PassListingStatus`.

**Controller**
- `TicketPassWebController` — trang pass + dang ban / go tin.
- `PassMarketWebController` — danh sach & chi tiet & mua.

**URL**
- `GET /me/bookings/{id}/ticket`
- `POST /me/bookings/{id}/ticket/list`
- `POST /me/bookings/{id}/ticket/unlist`
- `GET /pass-market`, `GET /pass-market/{id}`, `POST /pass-market/{id}/buy`

---

## 3.9 Xem truoc dia diem den (de sau)

**Chuc nang lam gi**
- Xem mo hinh/preview dia diem (3D/360 hoac media).
- Uu tien de sau khi xong toan bo chuc nang cot loi.

**Trang thai**
- Chua lam, dat sau cung.

---

## 4) Danh sach Controller can bo sung

Bat buoc de day du bo chuc nang con thieu:
- `AdminBookingWebController`
- `AdminPromotionWebController`
- `AdminReportWebController`
- `RewardWebController`
- `AdminRewardWebController`
- `TicketPassWebController`, `PassMarketWebController` (giai doan dac biet)

Tach them de code sach hon (neu can):
- `AdminLocationWebController`
- `AdminTourWebController`
- `AdminScheduleWebController`

---

## 5) Thu tu uu tien thuc hien tu bay gio

1. [x] Quan ly booking cho admin  
2. [x] Quan ly khuyen mai (CRUD + validation dieu kien)  
3. [x] Mail xac nhan dat/huy tour  
4. [x] Dashboard thong ke  
5. [x] Tich diem doi qua (redeem)  
6. [x] Goi y dia diem noi bat  
7. [x] Lich trinh tour chi tiet  
8. [x] Pass ve  
9. [x] Xem truoc dia diem den

---

## 6) DoD - Dinh nghia "hoan chinh"

Chi danh dau hoan chinh khi dat tat ca:

- [ ] Toan bo URL MVC hoat dong dung, khong route loi.
- [ ] User dat tour end-to-end chay that tren DB.
- [ ] Admin quan ly du booking/tour/location/schedule/promotion.
- [ ] Co dashboard thong ke toi thieu 3 chi so chinh.
- [ ] Co email xac nhan dat/huy tour.
- [ ] Co luong doi qua bang diem va lich su diem day du.
- [ ] Compile + test pass (`mvnw.cmd -q test` va `mvnw.cmd -q compile`).

---

## 7) Bang URL can bo sung (de code tiep)

| Module | URL du kien | HTTP | Controller de lam |
|--------|-------------|------|-------------------|
| Admin Booking | `/admin/bookings` | GET | `AdminBookingWebController` |
| Admin Booking | `/admin/bookings/{id}` | GET | `AdminBookingWebController` |
| Admin Booking | `/admin/bookings/{id}/status` | POST | `AdminBookingWebController` |
| Promotion | `/admin/promotions` | GET/POST | `AdminPromotionWebController` |
| Promotion | `/admin/promotions/{id}/update` | POST | `AdminPromotionWebController` |
| Promotion | `/admin/promotions/{id}/delete` | POST | `AdminPromotionWebController` |
| Reports | `/admin/reports` | GET | `AdminReportWebController` |
| Rewards User | `/me/rewards` | GET | `RewardWebController` |
| Rewards User | `/me/rewards/redeem` | POST | `RewardWebController` |
| Rewards Admin | `/admin/rewards/redemptions` | GET | `AdminRewardWebController` |
| Rewards Admin | `/admin/rewards/redemptions/{id}/status` | POST | `AdminRewardWebController` |
| Ticket Pass | `/me/bookings/{id}/ticket` | GET | `TicketPassWebController` |
| Ticket Pass | `/me/bookings/{id}/ticket/list` | POST | `TicketPassWebController` |
| Ticket Pass | `/me/bookings/{id}/ticket/unlist` | POST | `TicketPassWebController` |
| Khu pass ve | `/pass-market` | GET | `PassMarketWebController` |
| Khu pass ve | `/pass-market/{id}` | GET | `PassMarketWebController` |
| Khu pass ve | `/pass-market/{id}/buy` | POST | `PassMarketWebController` |

---

*Cap nhat file nay sau moi module hoan thanh de nhom nhin ngay duoc tien do va phan viec tiep theo.*
