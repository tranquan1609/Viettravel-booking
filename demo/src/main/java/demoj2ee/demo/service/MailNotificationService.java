package demoj2ee.demo.service;

import demoj2ee.demo.entity.Booking;
import demoj2ee.demo.entity.enums.BookingStatus;
import java.time.ZoneId;
import java.time.format.DateTimeFormatter;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.ObjectProvider;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.mail.SimpleMailMessage;
import org.springframework.mail.javamail.JavaMailSender;
import org.springframework.stereotype.Service;
import org.springframework.util.StringUtils;

@Service
public class MailNotificationService {

	private static final Logger log = LoggerFactory.getLogger(MailNotificationService.class);
	private static final DateTimeFormatter DATE_FORMAT = DateTimeFormatter.ofPattern("dd/MM/yyyy");

	private final JavaMailSender mailSender;
	private final String fromEmail;

	public MailNotificationService(
			ObjectProvider<JavaMailSender> mailSenderProvider,
			@Value("${app.mail.from:}") String appMailFrom,
			@Value("${spring.mail.username:}") String smtpUsername) {
		this.mailSender = mailSenderProvider.getIfAvailable();
		if (StringUtils.hasText(appMailFrom)) {
			this.fromEmail = appMailFrom.trim();
		} else if (StringUtils.hasText(smtpUsername)) {
			this.fromEmail = smtpUsername.trim();
		} else {
			this.fromEmail = "no-reply@viettravel.local";
		}
	}

	public void sendBookingCreated(Booking booking) {
		sendBookingMail(booking, "Xac nhan dat tour thanh cong", false);
	}

	public void sendBookingCancelled(Booking booking, String actor) {
		String subject = "Thong bao huy booking #" + booking.getId();
		StringBuilder body = new StringBuilder();
		body.append("Booking #").append(booking.getId()).append(" da bi huy.\n");
		body.append("Nguoi thuc hien: ").append(actor).append("\n");
		body.append("Tour: ").append(resolveTourName(booking)).append("\n");
		body.append("Trang thai hien tai: ").append(booking.getStatus()).append("\n");
		body.append("So tien: ").append(booking.getFinalPrice()).append(" VND\n");
		send(booking, subject, body.toString());
	}

	public void sendBookingStatusChanged(Booking booking, BookingStatus oldStatus, BookingStatus newStatus) {
		String subject = "Cap nhat trang thai booking #" + booking.getId();
		StringBuilder body = new StringBuilder();
		body.append("Booking #").append(booking.getId()).append(" da duoc cap nhat.\n");
		body.append("Tour: ").append(resolveTourName(booking)).append("\n");
		body.append("Trang thai cu: ").append(oldStatus).append("\n");
		body.append("Trang thai moi: ").append(newStatus).append("\n");
		body.append("So tien: ").append(booking.getFinalPrice()).append(" VND\n");
		send(booking, subject, body.toString());
	}

	private void sendBookingMail(Booking booking, String subject, boolean includeActor) {
		StringBuilder body = new StringBuilder();
		body.append("Cam on ban da dat tour tai VietTravel Booking.\n\n");
		body.append("Ma booking: ").append(booking.getId()).append("\n");
		body.append("Tour: ").append(resolveTourName(booking)).append("\n");
		body.append("Ngay khoi hanh: ").append(resolveStartDate(booking)).append("\n");
		body.append("So luong khach: ").append(booking.getPartySize()).append("\n");
		body.append("Tong thanh toan: ").append(booking.getFinalPrice()).append(" VND\n");
		body.append("Trang thai: ").append(booking.getStatus()).append("\n");
		if (includeActor) {
			body.append("Nguoi cap nhat: He thong\n");
		}
		body.append("\nChuc ban co chuyen di tuyet voi!");
		send(booking, subject, body.toString());
	}

	public void sendRegistrationVerificationCode(String toEmail, String username, String code) {
		if (toEmail == null || toEmail.isBlank()) {
			return;
		}
		if (mailSender == null) {
			log.warn("SMTP chua cau hinh — khong gui email. Ma xac thuc dang ky ({} / {}): {}", username, toEmail, code);
			return;
		}
		String body = "Xin chao " + username + ",\n\n"
				+ "Ma xac thuc dang ky tai khoan VietTravel Booking cua ban la: " + code + "\n\n"
				+ "Ma co hieu luc trong 30 phut. Nhap ma tren trang dang ky de hoan tat.\n\n"
				+ "Neu ban khong dang ky, hay bo qua email nay.\n";
		try {
			SimpleMailMessage message = new SimpleMailMessage();
			message.setFrom(fromEmail);
			message.setTo(toEmail);
			message.setSubject("Ma xac thuc dang ky - VietTravel Booking");
			message.setText(body);
			mailSender.send(message);
		} catch (Exception ex) {
			log.warn("Khong gui duoc email xac thuc toi {}: {}", toEmail, ex.getMessage());
		}
	}

	private void send(Booking booking, String subject, String body) {
		if (booking.getUser() == null || booking.getUser().getEmail() == null || booking.getUser().getEmail().isBlank()) {
			return;
		}
		if (mailSender == null) {
			log.info("Mail sender is not configured; skip sending booking email {}", booking.getId());
			return;
		}
		try {
			SimpleMailMessage message = new SimpleMailMessage();
			message.setFrom(fromEmail);
			message.setTo(booking.getUser().getEmail());
			message.setSubject(subject);
			message.setText(body);
			mailSender.send(message);
		} catch (Exception ex) {
			log.warn("Unable to send booking email for booking {}: {}", booking.getId(), ex.getMessage());
		}
	}

	private String resolveTourName(Booking booking) {
		if (booking.getSchedule() == null || booking.getSchedule().getTour() == null) {
			return "Khong ro";
		}
		return booking.getSchedule().getTour().getName();
	}

	private String resolveStartDate(Booking booking) {
		if (booking.getSchedule() == null || booking.getSchedule().getStartDate() == null) {
			return "Khong ro";
		}
		return booking.getSchedule().getStartDate().atStartOfDay(ZoneId.systemDefault()).format(DATE_FORMAT);
	}
}
