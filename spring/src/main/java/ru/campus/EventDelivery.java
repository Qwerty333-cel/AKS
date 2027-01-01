package ru.campus;

import com.fasterxml.jackson.databind.ObjectMapper;
import jakarta.jms.*;
import org.springframework.beans.factory.ObjectProvider;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.jms.annotation.JmsListener;
import org.springframework.jms.core.JmsTemplate;
import org.springframework.mail.SimpleMailMessage;
import org.springframework.mail.javamail.JavaMailSender;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

@Component
public class EventDelivery {
    private final JdbcTemplate sql;
    private final JmsTemplate jms;
    private final ObjectMapper mapper;
    private final ObjectProvider<JavaMailSender> mailer;
    @Value("${campus.mail.to}") private String to;
    @Value("${campus.mail.from}") private String from;
    @Value("${campus.queue.audit}") private String auditQueue;
    @Value("${campus.queue.mail}") private String mailQueue;

    public EventDelivery(JdbcTemplate sql, JmsTemplate jms, ObjectMapper mapper, ObjectProvider<JavaMailSender> mailer) {
        this.sql = sql;
        this.jms = jms;
        this.mapper = mapper;
        this.mailer = mailer;
    }

    // До подтверждения обоих обработчиков возможна повторная доставка по eventId.
    @Scheduled(fixedDelay = 600)
    public void publish() {
        sql.update("""
            delete from outbox o where exists
            (select 1 from audit_log a where a.id=o.id and
             (a.action <> 'DELETE' or exists (select 1 from notices n where n.id=o.id)))
            """);
        sql.query("select id,payload from outbox where next_try<=current_timestamp order by id limit 50", rs -> {
            long id = rs.getLong(1);
            String payload = rs.getString(2);
            for (String queue : new String[]{auditQueue, mailQueue}) {
                jms.send(queue, session -> {
                    TextMessage msg = session.createTextMessage(payload);
                    msg.setLongProperty("eventId",id);
                    return msg;
                });
            }
            sql.update("update outbox set next_try=dateadd('SECOND',10,current_timestamp) where id=?",id);
        });
    }

    private Change parse(Message message) throws Exception {
        if (!(message instanceof TextMessage text) || !message.propertyExists("eventId")
            || message.getLongProperty("eventId") <= 0) throw new IllegalArgumentException("Неверный тип события");
        Change event = mapper.readValue(text.getText(),Change.class);
        if (event == null || !event.valid()) throw new IllegalArgumentException("Неверные данные события");
        return event;
    }

    @JmsListener(destination="${campus.queue.audit}")
    @Transactional
    public void audit(Message message) throws Exception {
        Change c = parse(message);
        long id = message.getLongProperty("eventId");
        sql.update("""
            insert into audit_log(id,occurred,action,kind,entity_id,details)
            select ?,?,?,?,?,? where not exists (select 1 from audit_log where id=?)
            """,id,c.occurred(),c.action(),c.kind(),c.entityId(),c.details().toString(),id);
    }

    @JmsListener(destination="${campus.queue.mail}")
    @Transactional
    public void notifyDeletion(Message message) throws Exception {
        Change c = parse(message);
        if (!"DELETE".equals(c.action())) return;
        long id = message.getLongProperty("eventId");
        String title = (c.kind().equals("student") ? "Удалена запись студента — " : "Удалена группа — ")
            + c.details().get(c.labelField()).asText();
        String body = title + "\nID " + c.entityId() + "\n" + c.occurred() + "\n" + c.details().toPrettyString();
        sql.update("""
            insert into notices(id,occurred,subject,body,status)
            select ?,?,?,?,? where not exists (select 1 from notices where id=?)
            """,id,c.occurred(),title,body,to.isBlank() || mailer.getIfAvailable()==null ? "DEMO" : "PENDING",id);
    }

    @Scheduled(fixedDelay = 3000)
    public void sendMail() {
        if (to.isBlank() || mailer.getIfAvailable()==null) return;
        sql.query("select id,subject,body from notices where status='PENDING' order by id limit 10", rs -> {
            SimpleMailMessage mail = new SimpleMailMessage();
            mail.setFrom(from);
            mail.setTo(to.split("\\s*,\\s*"));
            mail.setSubject(rs.getString(2));
            mail.setText(rs.getString(3));
            String result;
            try {
                mailer.getObject().send(mail);
                result = "SENT";
            } catch (org.springframework.mail.MailException ex) {
                result = "ERROR";
            }
            sql.update("update notices set status=? where id=?",result,rs.getLong(1));
        });
    }
}
