package com.gymflow.config;

import com.gymflow.model.*;
import com.gymflow.model.Enums.Gender;
import com.gymflow.model.Enums.MemberStatus;
import com.gymflow.model.Enums.PaymentMethod;
import com.gymflow.model.Enums.Role;
import com.gymflow.repository.*;
import com.gymflow.service.SubscriptionService;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.CommandLineRunner;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Component;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.transaction.PlatformTransactionManager;
import org.springframework.transaction.support.TransactionTemplate;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Random;

/**
 * Creates the first admin account on an empty database and, optionally,
 * realistic demo data so the app looks alive in a portfolio demo.
 */
@Component
public class DataSeeder implements CommandLineRunner {

    private static final Logger log = LoggerFactory.getLogger(DataSeeder.class);

    private final AppUserRepository userRepository;
    private final MembershipPlanRepository planRepository;
    private final TrainerRepository trainerRepository;
    private final MemberRepository memberRepository;
    private final SubscriptionRepository subscriptionRepository;
    private final PaymentRepository paymentRepository;
    private final AttendanceRepository attendanceRepository;
    private final PasswordEncoder passwordEncoder;
    private final TransactionTemplate tx;
    private final JdbcTemplate jdbc;

    @Value("${gymflow.admin.username:admin}")
    private String adminUsername;

    @Value("${gymflow.admin.password:admin123}")
    private String adminPassword;

    @Value("${gymflow.seed-demo-data:false}")
    private boolean seedDemoData;

    public DataSeeder(AppUserRepository userRepository,
                      MembershipPlanRepository planRepository,
                      TrainerRepository trainerRepository,
                      MemberRepository memberRepository,
                      SubscriptionRepository subscriptionRepository,
                      PaymentRepository paymentRepository,
                      AttendanceRepository attendanceRepository,
                      PasswordEncoder passwordEncoder,
                      PlatformTransactionManager transactionManager,
                      JdbcTemplate jdbc) {
        this.userRepository = userRepository;
        this.planRepository = planRepository;
        this.trainerRepository = trainerRepository;
        this.memberRepository = memberRepository;
        this.subscriptionRepository = subscriptionRepository;
        this.paymentRepository = paymentRepository;
        this.attendanceRepository = attendanceRepository;
        this.passwordEncoder = passwordEncoder;
        this.tx = new TransactionTemplate(transactionManager);
        this.jdbc = jdbc;
    }

    /**
     * Each step runs in its own transaction and never stops the app from starting. On serverless
     * hosting several copies of the app can start at the same moment; if two of them try to create
     * the same account, one simply logs a warning instead of crashing.
     */
    @Override
    public void run(String... args) {
        // Databases created before the VIEWER role existed have a check rule that only allows
        // ADMIN and STAFF. Remove it so Viewer accounts can be saved (no-op when it isn't there).
        safely("role rule update", () ->
                jdbc.execute("ALTER TABLE app_users DROP CONSTRAINT IF EXISTS app_users_role_check"));
        safely("admin account", () -> {
            if (userRepository.count() == 0) {
                userRepository.save(new AppUser(adminUsername, passwordEncoder.encode(adminPassword),
                        "Gym Administrator", Role.ADMIN));
                log.info("Created admin account '{}'", adminUsername);
            }
        });
        if (seedDemoData) {
            // Demo logins are added if missing, so they also appear on an existing database.
            safely("staff demo account", () -> createUserIfMissing("staff", "staff123", "Front Desk", Role.STAFF));
            safely("viewer demo account", () -> createUserIfMissing("demo", "demo123", "Demo Viewer", Role.VIEWER));
            safely("demo data", () -> {
                if (memberRepository.count() == 0) {
                    seedDemo();
                    log.info("Demo data created");
                }
            });
        }
    }

    private void safely(String step, Runnable work) {
        try {
            tx.executeWithoutResult(status -> work.run());
        } catch (RuntimeException ex) {
            log.warn("Skipped {} during startup: {}", step, ex.getMessage());
        }
    }

    private void createUserIfMissing(String username, String password, String fullName, Role role) {
        if (!userRepository.existsByUsername(username)) {
            userRepository.save(new AppUser(username, passwordEncoder.encode(password), fullName, role));
            log.info("Created demo account '{}'", username);
        }
    }

    private void seedDemo() {
        List<MembershipPlan> plans = planRepository.saveAll(List.of(
                new MembershipPlan("Monthly", "Full gym access for one month", 1, new BigDecimal("50.00")),
                new MembershipPlan("Student Monthly", "Monthly access with a valid student ID", 1, new BigDecimal("35.00")),
                new MembershipPlan("Quarterly", "Three months of access, save 10%", 3, new BigDecimal("135.00")),
                new MembershipPlan("Half-Yearly", "Six months of access plus 2 PT sessions", 6, new BigDecimal("250.00")),
                new MembershipPlan("Annual", "Twelve months of access, best value", 12, new BigDecimal("450.00"))));

        List<Trainer> trainers = trainerRepository.saveAll(List.of(
                new Trainer("Marcus Reed", "marcus@gymflow.demo", "+1 555 0101", "Strength & Conditioning"),
                new Trainer("Aisha Khan", "aisha@gymflow.demo", "+1 555 0102", "Yoga & Mobility"),
                new Trainer("Diego Alvarez", "diego@gymflow.demo", "+1 555 0103", "CrossFit / HIIT"),
                new Trainer("Hannah Liu", "hannah@gymflow.demo", "+1 555 0104", "Weight Loss & Nutrition")));

        String[][] people = {
                {"James", "Carter", "MALE"}, {"Sofia", "Martinez", "FEMALE"}, {"Liam", "Johnson", "MALE"},
                {"Emma", "Williams", "FEMALE"}, {"Noah", "Brown", "MALE"}, {"Olivia", "Davis", "FEMALE"},
                {"Ethan", "Wilson", "MALE"}, {"Ava", "Anderson", "FEMALE"}, {"Lucas", "Thomas", "MALE"},
                {"Mia", "Taylor", "FEMALE"}, {"Kavindu", "Perera", "MALE"}, {"Nethmi", "Silva", "FEMALE"},
                {"Oliver", "Moore", "MALE"}, {"Isabella", "Jackson", "FEMALE"}, {"Arjun", "Mehta", "MALE"},
                {"Chloe", "White", "FEMALE"}, {"Daniel", "Harris", "MALE"}, {"Grace", "Lee", "FEMALE"}
        };

        Random random = new Random(42);
        LocalDate today = LocalDate.now();
        PaymentMethod[] methods = PaymentMethod.values();

        for (int i = 0; i < people.length; i++) {
            Member m = new Member();
            m.setFirstName(people[i][0]);
            m.setLastName(people[i][1]);
            m.setGender(Gender.valueOf(people[i][2]));
            m.setEmail(people[i][0].toLowerCase() + "." + people[i][1].toLowerCase() + "@example.com");
            m.setPhone(String.format("+1 555 %04d", 2000 + i));
            m.setDateOfBirth(today.minusYears(19 + random.nextInt(30)).minusDays(random.nextInt(365)));
            m.setAddress((100 + i * 7) + " Main Street");
            m.setJoinDate(today.minusDays(20 + random.nextInt(400)));
            m.setStatus(i == 16 ? MemberStatus.INACTIVE : MemberStatus.ACTIVE);
            m.setTrainer(i % 3 == 0 ? null : trainers.get(i % trainers.size()));
            m = memberRepository.save(m);
            m.setMemberCode(String.format("GF-%05d", m.getId()));

            MembershipPlan plan = plans.get(i % plans.size());
            // Mix of active, expiring-this-week and expired subscriptions.
            LocalDate start;
            if (i % 6 == 0) {
                start = today.minusMonths(plan.getDurationMonths()).plusDays(3 + random.nextInt(4)); // expiring soon
            } else if (i % 7 == 0) {
                start = today.minusMonths(plan.getDurationMonths()).minusDays(10); // expired
            } else {
                start = today.minusDays(random.nextInt(25));
            }
            Subscription s = new Subscription();
            s.setMember(m);
            s.setPlan(plan);
            s.setStartDate(start);
            s.setEndDate(SubscriptionService.calculateEndDate(start, plan.getDurationMonths()));
            s.setAmount(plan.getPrice());
            s = subscriptionRepository.save(s);

            // Most paid in full, some partially, a couple not yet.
            BigDecimal paid = switch (i % 5) {
                case 3 -> plan.getPrice().divide(BigDecimal.valueOf(2));
                case 4 -> i % 2 == 0 ? BigDecimal.ZERO : plan.getPrice();
                default -> plan.getPrice();
            };
            if (paid.signum() > 0) {
                Payment p = new Payment();
                p.setMember(m);
                p.setSubscription(s);
                p.setAmount(paid);
                p.setMethod(methods[random.nextInt(methods.length)]);
                p.setPaymentDate(start.isAfter(today) ? today : start);
                p.setReference("RCPT-" + (1000 + i));
                p.setRecordedBy("staff");
                paymentRepository.save(p);
            }

            // Visits over the last 3 weeks.
            if (m.getStatus() == MemberStatus.ACTIVE && !s.getEndDate().isBefore(today)) {
                for (int d = 21; d >= 1; d--) {
                    if (random.nextInt(10) < 4) {
                        LocalDateTime in = today.minusDays(d).atTime(6 + random.nextInt(14), random.nextInt(60));
                        Attendance a = new Attendance(m, in);
                        a.setCheckOut(in.plusMinutes(40 + random.nextInt(80)));
                        attendanceRepository.save(a);
                    }
                }
                if (i % 4 == 1) {
                    attendanceRepository.save(new Attendance(m, LocalDateTime.now().minusMinutes(15 + random.nextInt(60))));
                }
            }
        }

        // Some older payments so the revenue chart has history.
        List<Member> members = memberRepository.findAll();
        for (int month = 1; month <= 5; month++) {
            int count = 6 + random.nextInt(6);
            for (int k = 0; k < count; k++) {
                Payment p = new Payment();
                p.setMember(members.get(random.nextInt(members.size())));
                p.setAmount(plans.get(random.nextInt(plans.size())).getPrice());
                p.setMethod(methods[random.nextInt(methods.length)]);
                p.setPaymentDate(today.minusMonths(month).withDayOfMonth(1 + random.nextInt(27)));
                p.setNotes("Previous plan renewal");
                p.setRecordedBy("staff");
                paymentRepository.save(p);
            }
        }
    }
}
