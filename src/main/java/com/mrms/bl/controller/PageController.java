package com.mrms.bl.controller;

import com.mrms.bl.dto.AuthDto.RegisterRequest;
import com.mrms.bl.dto.AuthDto.LoginRequest;
import com.mrms.bl.dto.AuthDto.UserResponse;
import com.mrms.bl.service.AuthService;
import com.mrms.bl.repository.*;
import com.mrms.bl.entity.*;
import com.mrms.bl.repository.BudgetRepository;
import com.mrms.bl.entity.Budget;

import jakarta.servlet.http.HttpServletRequest;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;

import java.time.LocalDateTime;
import java.util.*;
import java.util.stream.Collectors;

@Controller
public class PageController {

    @Autowired
    private AuthService authService;

    @Autowired
    private ComplaintRepository complaintRepository;

    @Autowired
    private UserRepository userRepository;

    @Autowired
    private BudgetRepository budgetRepository;

    @Autowired
    private CategoryRepository categoryRepository;

    @Autowired
    private DepartmentRepository departmentRepository;

    @Autowired
    private PaymentRepository paymentRepository;

    // NEW INJECTION
    @Autowired
    private FundRequestRepository fundRequestRepository;

    @Autowired
    private PasswordEncoder passwordEncoder;

    // ==========================================
    // AUTHENTICATION ROUTES
    // ==========================================

    @GetMapping("/")
    public String index() {
        return "index";
    }

    @GetMapping("/login")
    public String login(Model model) {
        model.addAttribute("loginDto", new LoginRequest());
        return "login";
    }

    @GetMapping("/register")
    public String register(Model model) {
        model.addAttribute("user", new RegisterRequest());
        return "register";
    }

    private void loadUserIntoModel(Model model, HttpServletRequest request) {
        Integer userId = (Integer) request.getAttribute("userId");
        if (userId != null) {
            UserResponse currentUser = authService.getCurrentUser(userId);
            model.addAttribute("user", currentUser);
        }
    }

    // ==========================================
    // ADMIN ROUTES
    // ==========================================

    @GetMapping("/admin/dashboard")
    public String adminDashboard(Model model, HttpServletRequest request) {
        loadUserIntoModel(model, request);

        Map<String, Long> stats = new HashMap<>();
        stats.put("totalComplaints", complaintRepository.count());
        stats.put("totalUsers", userRepository.count());
        stats.put("totalCategories", categoryRepository.count());
        stats.put("resolved", complaintRepository.countByStatus("resolved"));
        model.addAttribute("stats", stats);

        model.addAttribute("recentActivity", complaintRepository.findTop5ByOrderBySubmissionDateDesc());

        return "pages/admin/dashboard";
    }

    // --- USER MANAGEMENT ---
    @GetMapping("/admin/users")
    public String adminUsers(
            @RequestParam(value = "role", required = false, defaultValue = "all") String role,
            Model model,
            HttpServletRequest request) {

        loadUserIntoModel(model, request);

        List<User> users;
        if ("all".equalsIgnoreCase(role)) {
            users = userRepository.findAll();
        } else {
            users = userRepository.findByRole(role);
        }

        model.addAttribute("users", users.stream()
                .filter(u -> !"deleted".equalsIgnoreCase(u.getStatus()))
                .collect(Collectors.toList()));
        model.addAttribute("currentFilter", role);

        return "pages/admin/users";
    }

    @PostMapping("/admin/users/save")
    public String saveUser(
            @RequestParam(value = "id", required = false) Integer id,
            @RequestParam("name") String name,
            @RequestParam("email") String email,
            @RequestParam(value = "phone", required = false) String phone,
            @RequestParam(value = "address", required = false) String address,
            @RequestParam(value = "role", required = false) String role,
            @RequestParam(value = "password", required = false) String password) {

        User user = (id != null) ? userRepository.findById(id).orElse(new User()) : new User();

        if (id == null) {
            user.setStatus("active");
            if (email != null && email.contains("@")) {
                user.setUsername(email.split("@")[0]);
            }
        }

        user.setFullName(name);
        user.setEmail(email);
        user.setPhoneNumber(phone);
        user.setAddress(address);

        if (user.getRole() == null || !user.getRole().equalsIgnoreCase("admin")) {
            user.setRole(role != null ? role : "resident");
        }

        if (password != null && !password.trim().isEmpty()) {
            user.setPassword(passwordEncoder.encode(password));
        }

        userRepository.save(user);
        return "redirect:/admin/users";
    }

    @PostMapping("/admin/users/toggle-status/{id}")
    public String toggleUserStatus(@PathVariable("id") Integer id) {
        userRepository.findById(id).ifPresent(user -> {
            if (!"admin".equalsIgnoreCase(user.getRole())) {
                user.setStatus("active".equalsIgnoreCase(user.getStatus()) ? "inactive" : "active");
                userRepository.save(user);
            }
        });
        return "redirect:/admin/users";
    }

    @PostMapping("/admin/users/delete/{id}")
    public String deleteUser(@PathVariable("id") Integer id) {
        userRepository.findById(id).ifPresent(user -> {
            if (!"admin".equalsIgnoreCase(user.getRole())) {
                user.setStatus("deleted");
                userRepository.save(user);
            }
        });
        return "redirect:/admin/users";
    }

    // --- CATEGORY MANAGEMENT ---
    @GetMapping("/admin/categories")
    public String adminCategories(Model model, HttpServletRequest request) {
        loadUserIntoModel(model, request);
        model.addAttribute("categories", categoryRepository.findAll());
        model.addAttribute("departments", departmentRepository.findAll());
        return "pages/admin/categories";
    }

    @PostMapping("/admin/categories/save")
    public String saveCategory(
            @RequestParam(value = "id", required = false) Integer id,
            @RequestParam("name") String name,
            @RequestParam(value = "description", required = false) String description,
            @RequestParam(value = "departmentId", required = false) Integer departmentId) {

        Category category = (id != null) ? categoryRepository.findById(id).orElse(new Category()) : new Category();
        category.setName(name);
        category.setDescription(description);
        if (departmentId != null) {
            category.setDepartmentId(departmentId);
        }

        categoryRepository.save(category);
        return "redirect:/admin/categories";
    }

    @PostMapping("/admin/categories/delete/{id}")
    public String deleteCategory(@PathVariable("id") Integer id) {
        try {
            categoryRepository.deleteById(id);
        } catch (Exception e) {
            // Protects against database constraint violations
        }
        return "redirect:/admin/categories";
    }

    // --- FUND REQUESTS MANAGEMENT ---
    @GetMapping("/admin/fund-requests")
    public String adminFundRequests(
            @RequestParam(value = "tab", required = false, defaultValue = "requests") String tab,
            @RequestParam(value = "filter", required = false, defaultValue = "all") String filter,
            @RequestParam(value = "requestId", required = false) Integer requestId,
            Model model, HttpServletRequest request) {

        loadUserIntoModel(model, request);

        model.addAttribute("activeTab", tab);
        model.addAttribute("currentFilter", filter);

        List<FundRequest> allRequests = fundRequestRepository.findAll();

        // Handle "Requests" Tab & Filtering
        if ("requests".equals(tab)) {
            List<Map<String, Object>> displayRequests = new ArrayList<>();

            for (FundRequest fr : allRequests) {
                // Apply Filter
                if (!"all".equalsIgnoreCase(filter) && !filter.equalsIgnoreCase(fr.getStatus())) {
                    continue;
                }

                Map<String, Object> reqMap = new HashMap<>();
                reqMap.put("fundRequestId", fr.getFundRequestId());
                reqMap.put("title", fr.getTitle());
                reqMap.put("amount", fr.getAmount());
                reqMap.put("priority", fr.getPriority());
                reqMap.put("status", fr.getStatus());
                reqMap.put("createdAt", fr.getCreatedAt());

                // Fetch Names using the IDs
                userRepository.findById(fr.getSupervisorId())
                        .ifPresent(u -> reqMap.put("supervisorName", u.getFullName()));

                if (fr.getDepartmentId() != null) {
                    departmentRepository.findById(fr.getDepartmentId())
                            .ifPresent(d -> reqMap.put("departmentName", d.getName()));
                }

                displayRequests.add(reqMap);
            }
            model.addAttribute("fundRequests", displayRequests);
        }

        // Handle "Stats" Tab
        if ("stats".equals(tab)) {
            Map<String, Object> stats = new HashMap<>();
            Map<String, Object> summary = new HashMap<>();

            long pending = allRequests.stream().filter(r -> "pending".equalsIgnoreCase(r.getStatus())).count();
            long approved = allRequests.stream().filter(r -> "approved".equalsIgnoreCase(r.getStatus())).count();
            double totalApprovedAmt = allRequests.stream()
                    .filter(r -> "approved".equalsIgnoreCase(r.getStatus()))
                    .mapToDouble(r -> r.getAmount().doubleValue())
                    .sum();

            summary.put("totalRequests", allRequests.size());
            summary.put("pending", pending);
            summary.put("approved", approved);
            summary.put("totalApprovedAmount", totalApprovedAmt);
            stats.put("summary", summary);

            // Group by Department
            List<Map<String, Object>> deptStats = new ArrayList<>();
            List<Department> departments = departmentRepository.findAll();
            for (Department dept : departments) {
                long count = allRequests.stream().filter(r -> dept.getDepartmentId().equals(r.getDepartmentId())).count();
                if (count > 0) {
                    double totalAmt = allRequests.stream()
                            .filter(r -> dept.getDepartmentId().equals(r.getDepartmentId()))
                            .mapToDouble(r -> r.getAmount().doubleValue())
                            .sum();

                    Map<String, Object> ds = new HashMap<>();
                    ds.put("name", dept.getName());
                    ds.put("requestCount", count);
                    ds.put("totalAmount", totalAmt);
                    deptStats.add(ds);
                }
            }
            stats.put("byDepartment", deptStats);
            model.addAttribute("stats", stats);
        }

        // Handle Detail Modal (if a specific request is clicked)
        if (requestId != null) {
            fundRequestRepository.findById(requestId).ifPresent(fr -> {
                Map<String, Object> selected = new HashMap<>();
                selected.put("fundRequestId", fr.getFundRequestId());
                selected.put("requestNumber", fr.getRequestNumber() != null ? fr.getRequestNumber() : "REQ-" + fr.getFundRequestId());
                selected.put("title", fr.getTitle());
                selected.put("amount", fr.getAmount());
                selected.put("status", fr.getStatus());
                selected.put("description", fr.getDescription());

                if (fr.getDepartmentId() != null) {
                    departmentRepository.findById(fr.getDepartmentId())
                            .ifPresent(d -> selected.put("departmentName", d.getName()));
                }
                model.addAttribute("selectedRequest", selected);
            });
        }

        return "pages/admin/fund-requests";
    }

    // --- PROFILE PAGE ---
    @GetMapping("/profile")
    public String userProfile(Model model, HttpServletRequest request) {
        loadUserIntoModel(model, request);
        return "pages/profile"; // This tells Spring to look for src/main/resources/templates/pages/profile.html
    }

    @PostMapping("/admin/fund-requests/update-status/{id}")
    public String updateFundRequestStatus(
            @PathVariable("id") Integer id,
            @RequestParam("status") String status,
            @RequestParam(value = "rejectionReason", required = false) String rejectionReason,
            HttpServletRequest request) {

        Integer userId = (Integer) request.getAttribute("userId"); // The admin doing the review

        fundRequestRepository.findById(id).ifPresent(fr -> {
            fr.setStatus(status);
            fr.setReviewedBy(userId);
            fr.setReviewedAt(LocalDateTime.now());

            if ("rejected".equalsIgnoreCase(status)) {
                fr.setRejectionReason(rejectionReason);
            }

            fundRequestRepository.save(fr);
        });

        return "redirect:/admin/fund-requests";
    }

    // --- REPORTS MANAGEMENT ---
    @GetMapping("/admin/reports")
    public String adminReports(Model model, HttpServletRequest request) {
        loadUserIntoModel(model, request);

        List<Map<String, Object>> statusStats = complaintRepository.countByStatusGrouped().stream().map(row -> {
            Map<String, Object> map = new HashMap<>();
            map.put("status", row[0]);
            map.put("count", row[1]);
            return map;
        }).collect(Collectors.toList());
        model.addAttribute("complaintsByStatus", statusStats);

        long totalComplaints = complaintRepository.count();
        List<Map<String, Object>> catStats = complaintRepository.countByCategoryGrouped().stream().map(row -> {
            Map<String, Object> map = new HashMap<>();
            long count = (long) row[1];
            map.put("category", row[0] != null ? row[0] : "Uncategorized");
            map.put("count", count);
            map.put("percentage", totalComplaints > 0 ? (count * 100) / totalComplaints : 0);
            return map;
        }).collect(Collectors.toList());
        model.addAttribute("complaintsByCategory", catStats);

        List<Map<String, Object>> roleStats = userRepository.countByRoleGrouped().stream().map(row -> {
            Map<String, Object> map = new HashMap<>();
            map.put("role", row[0]);
            map.put("count", row[1]);
            return map;
        }).collect(Collectors.toList());
        model.addAttribute("userStats", roleStats);

        List<Map<String, Object>> payStats = paymentRepository.getPaymentStatsGrouped().stream().map(row -> {
            Map<String, Object> map = new HashMap<>();
            map.put("status", row[0]);
            map.put("count", row[1]);
            map.put("amount", row[2] != null ? row[2] : 0.00);
            return map;
        }).collect(Collectors.toList());
        model.addAttribute("paymentStats", payStats);

        return "pages/admin/reports";
    }

// ==========================================
    // FINANCE ROUTES
    // ==========================================

    @GetMapping("/finance/dashboard")
    public String financeDashboard(Model model, HttpServletRequest request) {
        loadUserIntoModel(model, request);

        // 1. Calculate Stats
        Map<String, Object> stats = new HashMap<>();
        stats.put("totalAmount", paymentRepository.getTotalPaymentAmount());
        stats.put("totalPayments", paymentRepository.count());
        stats.put("pendingCount", paymentRepository.countByStatus("pending"));
        stats.put("approvedCount", paymentRepository.countByStatus("approved"));
        model.addAttribute("stats", stats);

        // 2. Fetch recent payments and map the Complaint Title safely
        List<Payment> recent = paymentRepository.findTop5ByOrderByPaymentDateDesc();
        List<Map<String, Object>> displayPayments = new ArrayList<>();

        for (Payment p : recent) {
            Map<String, Object> pMap = new HashMap<>();
            pMap.put("paymentId", p.getPaymentId());
            pMap.put("amount", p.getAmount());
            pMap.put("status", p.getStatus());
            pMap.put("paymentDate", p.getPaymentDate());

            // Look up the complaint title securely using the complaintId
            if (p.getComplaintId() != null) {
                complaintRepository.findById(p.getComplaintId())
                        .ifPresent(c -> pMap.put("complaintTitle", c.getTitle()));
            } else {
                pMap.put("complaintTitle", "General/Unlinked Payment");
            }
            displayPayments.add(pMap);
        }

        model.addAttribute("recentPayments", displayPayments);

        return "pages/finance/dashboard";
    }

// ==========================================
    // SUPERVISOR ROUTES
    // ==========================================

    @GetMapping("/supervisor/dashboard")
    public String supervisorDashboard(Model model, HttpServletRequest request) {
        loadUserIntoModel(model, request);

        // Populate stats for the supervisor
        Map<String, Long> stats = new HashMap<>();
        stats.put("total", complaintRepository.count());
        stats.put("pending", complaintRepository.countByStatus("pending"));
        stats.put("inProgress", complaintRepository.countByStatus("in-progress"));
        stats.put("resolved", complaintRepository.countByStatus("resolved"));
        model.addAttribute("stats", stats);

        // Fetch recent complaints to display in the table
        List<Complaint> recent = complaintRepository.findTop5ByOrderBySubmissionDateDesc();
        model.addAttribute("recentComplaints", recent);

        return "pages/supervisor/dashboard";
    }

    @GetMapping("/supervisor/complaints")
    public String supervisorAllComplaints(
            @RequestParam(value = "filter", required = false, defaultValue = "all") String filter,
            @RequestParam(value = "search", required = false) String search,
            Model model, HttpServletRequest request) {

        loadUserIntoModel(model, request);

        List<Complaint> complaints;

        // 1. Handle the Category/Status filtering
        if ("unassigned".equalsIgnoreCase(filter)) {
            complaints = complaintRepository.findByProviderIdIsNullOrderBySubmissionDateDesc();
        } else if ("all".equalsIgnoreCase(filter)) {
            complaints = complaintRepository.findAllByOrderBySubmissionDateDesc();
        } else {
            complaints = complaintRepository.findByStatusOrderBySubmissionDateDesc(filter);
        }

        // 2. Handle the Search Bar text
        if (search != null && !search.trim().isEmpty()) {
            String searchTerm = search.toLowerCase();
            complaints = complaints.stream()
                    .filter(c -> c.getTitle().toLowerCase().contains(searchTerm) ||
                            (c.getLocation() != null && c.getLocation().toLowerCase().contains(searchTerm)))
                    .collect(Collectors.toList());
            model.addAttribute("searchTerm", search);
        }

        model.addAttribute("complaints", complaints);
        model.addAttribute("currentFilter", filter);

        return "pages/supervisor/complaints";
    }

    // ==========================================
    // SUPERVISOR: ASSIGN PROVIDER
    // ==========================================

// ==========================================
// SUPERVISOR: ASSIGN PROVIDER
// ==========================================

    @GetMapping("/supervisor/assign/{id}")
    public String showAssignProviderForm(@PathVariable("id") Integer id, Model model, HttpServletRequest request) {
        loadUserIntoModel(model, request);

        Optional<Complaint> complaintOpt = complaintRepository.findById(id);

        if (complaintOpt.isPresent()) {
            model.addAttribute("complaint", complaintOpt.get());

            // Fetch all users who have the role of 'provider'
            List<User> providers = userRepository.findByRole("provider");

            // Only send active providers to the frontend
            model.addAttribute("providers", providers.stream()
                    .filter(p -> "active".equalsIgnoreCase(p.getStatus()))
                    .collect(Collectors.toList()));

            // FIXED: Changed to match your actual HTML file name
            return "pages/supervisor/assign-provider";
        }

        // If complaint doesn't exist, go back
        return "redirect:/supervisor/complaints";
    }

    @PostMapping("/supervisor/assign/{id}")
    public String processAssignProvider(
            @PathVariable("id") Integer id,
            @RequestParam("providerId") Integer providerId,
            @RequestParam(value = "internalNotes", required = false) String internalNotes,
            HttpServletRequest request) {

        complaintRepository.findById(id).ifPresent(complaint -> {
            complaint.setProviderId(providerId);

            // If the status is still pending, automatically move it to in-progress
            if ("pending".equalsIgnoreCase(complaint.getStatus())) {
                complaint.setStatus("in-progress");
            }

            // Save any internal notes the supervisor adds for the provider
            if (internalNotes != null && !internalNotes.trim().isEmpty()) {
                complaint.setInternalNotes(internalNotes);
            }

            complaintRepository.save(complaint);
        });

        return "redirect:/supervisor/complaints";
    }

    // ==========================================
    // SUPERVISOR: FUND REQUESTS
    // ==========================================

    @GetMapping("/supervisor/fund-requests")
    public String supervisorFundRequests(Model model, HttpServletRequest request) {
        loadUserIntoModel(model, request);
        Integer userId = (Integer) request.getAttribute("userId");

        if (userId != null) {
            List<FundRequest> rawRequests = fundRequestRepository.findBySupervisorIdOrderByCreatedAtDesc(userId);
            List<Map<String, Object>> displayRequests = new ArrayList<>();

            for (FundRequest fr : rawRequests) {
                Map<String, Object> reqMap = new HashMap<>();
                reqMap.put("id", fr.getFundRequestId());
                reqMap.put("requestNumber", fr.getRequestNumber() != null ? fr.getRequestNumber() : "REQ-" + fr.getFundRequestId());
                reqMap.put("title", fr.getTitle());
                reqMap.put("description", fr.getDescription());
                reqMap.put("amount", fr.getAmount());
                reqMap.put("priority", fr.getPriority());
                reqMap.put("status", fr.getStatus());
                reqMap.put("createdAt", fr.getCreatedAt());

                // FIXED: Added department and category IDs so the Edit Modal works
                reqMap.put("departmentId", fr.getDepartmentId());
                reqMap.put("categoryId", fr.getCategoryId());

                // Fetch names for the table display
                if (fr.getDepartmentId() != null) {
                    departmentRepository.findById(fr.getDepartmentId()).ifPresent(d -> reqMap.put("departmentName", d.getName()));
                }
                if (fr.getCategoryId() != null) {
                    categoryRepository.findById(fr.getCategoryId()).ifPresent(c -> reqMap.put("categoryName", c.getName()));
                }

                displayRequests.add(reqMap);
            }
            model.addAttribute("fundRequests", displayRequests);
        }

        model.addAttribute("departments", departmentRepository.findAll());
        model.addAttribute("categories", categoryRepository.findAll());

        return "pages/supervisor/fund-requests";
    }

    @PostMapping("/supervisor/fund-requests/save")
    public String saveFundRequest(
            @RequestParam(value = "id", required = false) Integer id,
            @RequestParam("title") String title,
            @RequestParam("description") String description,
            @RequestParam("amount") java.math.BigDecimal amount,
            @RequestParam("priority") String priority,
            @RequestParam(value = "departmentId", required = false) Integer departmentId,
            HttpServletRequest request) {

        Integer userId = (Integer) request.getAttribute("userId");

        FundRequest fundRequest = (id != null) ? fundRequestRepository.findById(id).orElse(new FundRequest()) : new FundRequest();

        fundRequest.setTitle(title);
        fundRequest.setDescription(description);
        fundRequest.setAmount(amount);
        fundRequest.setPriority(priority);
        fundRequest.setDepartmentId(departmentId);

        // If it's a new request, set the defaults AND generate the Request Number BEFORE saving
        if (id == null) {
            fundRequest.setStatus("pending");
            fundRequest.setSupervisorId(userId);
            fundRequest.setCreatedAt(java.time.LocalDateTime.now());

            // Generate a unique 8-character string for the request number
            String uniqueID = java.util.UUID.randomUUID().toString().substring(0, 8).toUpperCase();
            fundRequest.setRequestNumber("REQ-" + uniqueID);
        }

        // Now it will save successfully on the first try without hitting the database constraint!
        fundRequestRepository.save(fundRequest);

        return "redirect:/supervisor/fund-requests";
    }

    @PostMapping("/supervisor/fund-requests/submit/{id}")
    public String submitFundRequest(@PathVariable("id") Integer id) {
        fundRequestRepository.findById(id).ifPresent(fr -> {
            if ("pending".equalsIgnoreCase(fr.getStatus())) {
                fr.setStatus("submitted"); // Sends it to Admin/Finance
                fundRequestRepository.save(fr);
            }
        });
        return "redirect:/supervisor/fund-requests";
    }

    @PostMapping("/supervisor/fund-requests/delete/{id}")
    public String deleteFundRequest(@PathVariable("id") Integer id) {
        fundRequestRepository.deleteById(id);
        return "redirect:/supervisor/fund-requests";
    }

    @PostMapping("/supervisor/fund-requests/upload/{id}")
    public String uploadFundRequestDoc(@PathVariable("id") Integer id, @RequestParam("file") org.springframework.web.multipart.MultipartFile file) {
        // Accepts the file from the UI safely to prevent a crash.
        // File storing logic (S3/Local) would go here!
        return "redirect:/supervisor/fund-requests";
    }


// ==========================================
    // PROVIDER ROUTES
    // ==========================================

    @GetMapping("/provider/dashboard")
    public String providerDashboard(Model model, HttpServletRequest request) {
        loadUserIntoModel(model, request);

        // Get the logged-in Provider's ID
        Integer userId = (Integer) request.getAttribute("userId");

        if (userId != null) {
            // Calculate stats specifically for this provider
            Map<String, Long> stats = new HashMap<>();
            stats.put("total", complaintRepository.countByProviderId(userId));
            stats.put("pending", complaintRepository.countByProviderIdAndStatus(userId, "pending"));
            stats.put("inProgress", complaintRepository.countByProviderIdAndStatus(userId, "in-progress"));
            stats.put("resolved", complaintRepository.countByProviderIdAndStatus(userId, "resolved"));

            model.addAttribute("stats", stats);

            // Fetch their assigned recent complaints
            List<Complaint> recent = complaintRepository.findTop5ByProviderIdOrderBySubmissionDateDesc(userId);
            model.addAttribute("recentComplaints", recent);
            model.addAttribute("recentActivity", recent);
        }

        return "pages/provider/dashboard";
    }

    // --- RESIDENT DASHBOARD ---
    @GetMapping("/resident/dashboard")
    public String residentDashboard(Model model, HttpServletRequest request) {
        loadUserIntoModel(model, request);

        // Get the ID of the currently logged-in resident
        Integer userId = (Integer) request.getAttribute("userId");

        if (userId != null) {
            // Calculate stats specific to this resident
            Map<String, Long> stats = new HashMap<>();
            stats.put("total", complaintRepository.countByResidentId(userId));
            stats.put("pending", complaintRepository.countByResidentIdAndStatus(userId, "pending"));
            stats.put("inProgress", complaintRepository.countByResidentIdAndStatus(userId, "in-progress"));
            stats.put("resolved", complaintRepository.countByResidentIdAndStatus(userId, "resolved"));
            stats.put("rejected", complaintRepository.countByResidentIdAndStatus(userId, "rejected"));

            model.addAttribute("stats", stats);

            // Fetch their recent complaints
            // Note: I am sending it as both "recentComplaints" and "recentActivity"
            // just in case your HTML file uses the variable name from the admin page
            List<Complaint> recent = complaintRepository.findTop5ByResidentIdOrderBySubmissionDateDesc(userId);
            model.addAttribute("recentComplaints", recent);
            model.addAttribute("recentActivity", recent);
        }

        return "pages/resident/dashboard";
    }
    // ==========================================
    // RESIDENT: SUBMIT COMPLAINT
    // ==========================================

    @GetMapping("/resident/submit-complaint")
    public String showSubmitComplaintForm(Model model, HttpServletRequest request) {
        loadUserIntoModel(model, request);

        // Fetch categories to populate the dropdown in the form
        model.addAttribute("categories", categoryRepository.findAll());

        return "pages/resident/submit-complaint";
    }

    @PostMapping("/resident/submit-complaint")
    public String processComplaintSubmission(
            @RequestParam("title") String title,
            @RequestParam("categoryId") Integer categoryId,
            @RequestParam("priority") String priority,
            @RequestParam("location") String location,
            @RequestParam("description") String description,
            @RequestParam(value = "image", required = false) org.springframework.web.multipart.MultipartFile image,
            HttpServletRequest request) {

        // Get the logged-in resident's ID
        Integer residentId = (Integer) request.getAttribute("userId");

        if (residentId != null) {
            Complaint complaint = new Complaint();
            complaint.setTitle(title);
            complaint.setCategoryId(categoryId);
            complaint.setPriority(priority);
            complaint.setLocation(location);
            complaint.setDescription(description);
            complaint.setResidentId(residentId);
            complaint.setStatus("pending");
            complaint.setIsDeleted(false);

            /* * Note on Images: Your Complaint.java entity does not currently have
             * a variable to store image URLs/paths. The controller accepts the file
             * so it doesn't crash, but it currently discards the image.
             * If you want to save images, we need to add a String column to the
             * complaint table and add Amazon S3 or local file storage logic here.
             */

            complaintRepository.save(complaint);
        }

        // Redirect back to dashboard after successfully saving
        return "redirect:/resident/dashboard";
    }

    // ==========================================
    // RESIDENT: MY COMPLAINTS
    // ==========================================

    @GetMapping("/resident/my-complaints")
    public String residentMyComplaints(
            @RequestParam(value = "status", required = false, defaultValue = "all") String status,
            Model model, HttpServletRequest request) {

        loadUserIntoModel(model, request);

        Integer userId = (Integer) request.getAttribute("userId");

        if (userId != null) {
            List<Complaint> myComplaints;

            // Check if user clicked a specific filter tab
            if ("all".equalsIgnoreCase(status)) {
                myComplaints = complaintRepository.findByResidentIdOrderBySubmissionDateDesc(userId);
            } else {
                myComplaints = complaintRepository.findByResidentIdAndStatusOrderBySubmissionDateDesc(userId, status);
            }

            model.addAttribute("complaints", myComplaints);
            model.addAttribute("currentFilter", status); // Passes the active tab back to HTML
        }

        return "pages/resident/my-complaints";
    }

    // ==========================================
    // RESIDENT: COMPLAINT DETAILS
    // ==========================================

    @GetMapping("/resident/complaints/{id}")
    public String viewComplaintDetails(@PathVariable("id") Integer id, Model model, HttpServletRequest request) {
        loadUserIntoModel(model, request);
        Integer userId = (Integer) request.getAttribute("userId");

        if (userId != null) {
            Optional<Complaint> complaintOpt = complaintRepository.findById(id);

            // Security check: Make sure the complaint exists AND belongs to this resident
            if (complaintOpt.isPresent() && complaintOpt.get().getResidentId().equals(userId)) {
                model.addAttribute("complaint", complaintOpt.get());

                // Passing an empty list for history to prevent the HTML from crashing
                // until you build the ComplaintHistory entity and repository.
                model.addAttribute("history", new ArrayList<>());

                return "pages/resident/complaint-details";
            }
        }

        // If the complaint doesn't exist or doesn't belong to them, kick them back to the list
        return "redirect:/resident/my-complaints";
    }

    // ==========================================
    // RESIDENT: PAYMENTS & DONATIONS
    // ==========================================

    @PostMapping("/resident/payments/create")
    public String createPayment(
            @RequestParam("complaint_id") Integer complaintId,
            @RequestParam("paymentType") String paymentType,
            @RequestParam("amount") java.math.BigDecimal amount,
            @RequestParam(value = "description", required = false) String description,
            @RequestParam(value = "proof", required = false) org.springframework.web.multipart.MultipartFile proof,
            HttpServletRequest request) {

        // Get the logged-in resident's ID securely from the session/token
        Integer residentId = (Integer) request.getAttribute("userId");

        if (residentId != null) {
            Payment payment = new Payment();

            // Accurately mapped to your Payment.java entity
            payment.setComplaintId(complaintId);
            payment.setPayerId(residentId); // Maps to payer_id
            payment.setPaymentType(paymentType);
            payment.setAmount(amount);
            payment.setDescription(description);
            payment.setStatus("pending");
            payment.setPaymentDate(java.time.LocalDateTime.now()); // Sets the current date

            /* Note on Proof of Payment: Since your Payment.java entity does not
             * have a field for storing the image URL/path, the file is accepted
             * by the controller so it doesn't crash, but it isn't saved to the DB.
             */

            paymentRepository.save(payment);
        }

        // Redirect safely back to the exact complaint page they were just looking at
        return "redirect:/resident/complaints/" + complaintId;
    }

// ==========================================
    // PROVIDER: ASSIGNED COMPLAINTS
    // ==========================================

    @GetMapping("/provider/complaints")
    public String providerAssignedComplaints(
            @RequestParam(value = "status", required = false, defaultValue = "all") String status,
            Model model, HttpServletRequest request) {

        loadUserIntoModel(model, request);
        Integer userId = (Integer) request.getAttribute("userId");

        if (userId != null) {
            List<Complaint> complaints;

            if ("all".equalsIgnoreCase(status)) {
                complaints = complaintRepository.findByProviderIdOrderBySubmissionDateDesc(userId);
            } else {
                complaints = complaintRepository.findByProviderIdAndStatusOrderBySubmissionDateDesc(userId, status);
            }

            model.addAttribute("complaints", complaints);
            model.addAttribute("currentFilter", status);
        }

        // Make sure this matches your exact HTML filename!
        return "pages/provider/assigned-complaints";
    }

    @PostMapping("/provider/complaints/accept/{id}")
    public String acceptComplaintAssignment(@PathVariable("id") Integer id, HttpServletRequest request) {
        Integer userId = (Integer) request.getAttribute("userId");

        complaintRepository.findById(id).ifPresent(complaint -> {
            // Security check: Only the assigned provider can accept it
            if (userId.equals(complaint.getProviderId()) && "pending".equalsIgnoreCase(complaint.getStatus())) {
                complaint.setStatus("in-progress");
                complaintRepository.save(complaint);
            }
        });

        return "redirect:/provider/complaints";
    }

    // ==========================================
    // PROVIDER: UPDATE STATUS
    // ==========================================

    // NEW ROUTE: Catches the click from the Sidebar and provides a dropdown selector
    @GetMapping("/provider/update-status")
    public String showUpdateStatusEmptyState(Model model, HttpServletRequest request) {
        loadUserIntoModel(model, request);
        Integer userId = (Integer) request.getAttribute("userId");

        if (userId != null) {
            // Fetch all tasks assigned to this provider so they can pick one
            List<Complaint> activeTasks = complaintRepository.findByProviderIdOrderBySubmissionDateDesc(userId);
            model.addAttribute("activeTasks", activeTasks);
        }

        return "pages/provider/update-status";
    }
    @GetMapping("/provider/update-status/{id}")
    public String showUpdateStatusForm(@PathVariable("id") Integer id, Model model, HttpServletRequest request) {
        loadUserIntoModel(model, request);
        Integer userId = (Integer) request.getAttribute("userId");

        Optional<Complaint> complaintOpt = complaintRepository.findById(id);

        // Verify the complaint exists AND is actually assigned to the logged-in provider
        if (complaintOpt.isPresent() && userId.equals(complaintOpt.get().getProviderId())) {
            model.addAttribute("complaint", complaintOpt.get());

            // Note: Assuming you save the HTML file as update-status.html
            return "pages/provider/update-status";
        }

        // Redirect away if the complaint doesn't exist or doesn't belong to them
        return "redirect:/provider/complaints";
    }

    @PostMapping("/provider/complaints/update-status/{id}")
    public String processUpdateStatus(
            @PathVariable("id") Integer id,
            @RequestParam("status") String status,
            @RequestParam(value = "notes", required = false) String notes,
            HttpServletRequest request) {

        Integer userId = (Integer) request.getAttribute("userId");

        complaintRepository.findById(id).ifPresent(complaint -> {
            // Security Check: Only allow updates if they are the assigned provider
            if (userId.equals(complaint.getProviderId())) {
                complaint.setStatus(status);

                // Safely append new notes to existing internal notes
                if (notes != null && !notes.trim().isEmpty()) {
                    String existingNotes = complaint.getInternalNotes() != null ? complaint.getInternalNotes() + "\n" : "";
                    complaint.setInternalNotes(existingNotes + "[Provider Update]: " + notes.trim());
                }

                complaintRepository.save(complaint);
            }
        });

        return "redirect:/provider/complaints";
    }



    @PostMapping("/provider/complaints/reject/{id}")
    public String rejectComplaintAssignment(@PathVariable("id") Integer id, HttpServletRequest request) {
        Integer userId = (Integer) request.getAttribute("userId");

        complaintRepository.findById(id).ifPresent(complaint -> {
            // Security check: Only the assigned provider can reject it
            if (userId.equals(complaint.getProviderId())) {
                // Unassign the provider so the supervisor can reassign it
                complaint.setProviderId(null);

                String existingNotes = complaint.getInternalNotes() != null ? complaint.getInternalNotes() + "\n" : "";
                complaint.setInternalNotes(existingNotes + "[System]: Provider ID #" + userId + " rejected the assignment.");

                complaintRepository.save(complaint);
            }
        });

        return "redirect:/provider/complaints";
    }

    // ==========================================
    // FINANCE: FUND REQUESTS REVIEW
    // ==========================================

    @GetMapping("/finance/fund-requests")
    public String financeFundRequests(
            @RequestParam(value = "status", required = false, defaultValue = "all") String status,
            Model model, HttpServletRequest request) {

        loadUserIntoModel(model, request);

        // 1. Calculate Stats securely
        Map<String, Object> summary = new HashMap<>();
        summary.put("totalRequests", fundRequestRepository.count());
        summary.put("pending", fundRequestRepository.countByStatus("submitted")); // 'submitted' by supervisor means pending for finance
        summary.put("approved", fundRequestRepository.countByStatus("approved"));
        summary.put("totalApprovedAmount", fundRequestRepository.getTotalApprovedAmount());

        Map<String, Object> stats = new HashMap<>();
        stats.put("summary", summary);
        model.addAttribute("stats", stats);

        // 2. Fetch Requests
        List<FundRequest> rawRequests;
        if ("all".equalsIgnoreCase(status)) {
            rawRequests = fundRequestRepository.findAllByOrderByCreatedAtDesc();
        } else {
            rawRequests = fundRequestRepository.findByStatusOrderByCreatedAtDesc(status);
        }

        // 3. Map Data Safely for HTML to prevent 500 crashes
        List<Map<String, Object>> displayRequests = new ArrayList<>();
        for (FundRequest fr : rawRequests) {
            Map<String, Object> reqMap = new HashMap<>();
            reqMap.put("fundRequestId", fr.getFundRequestId());
            reqMap.put("requestNumber", fr.getRequestNumber() != null ? fr.getRequestNumber() : "REQ-" + fr.getFundRequestId());
            reqMap.put("title", fr.getTitle());
            reqMap.put("description", fr.getDescription());
            reqMap.put("amount", fr.getAmount());
            reqMap.put("priority", fr.getPriority());
            reqMap.put("status", fr.getStatus());
            reqMap.put("createdAt", fr.getCreatedAt());

            // Safely grab Supervisor and Department Names
            if (fr.getSupervisorId() != null) {
                userRepository.findById(fr.getSupervisorId()).ifPresent(u -> reqMap.put("supervisorName", u.getFullName()));
            }
            if (fr.getDepartmentId() != null) {
                departmentRepository.findById(fr.getDepartmentId()).ifPresent(d -> reqMap.put("departmentName", d.getName()));
            }

            displayRequests.add(reqMap);
        }

        model.addAttribute("fundRequests", displayRequests);
        model.addAttribute("currentFilter", status);

        // Ensure this matches your filename exactly!
        return "pages/finance/fund-request-review";
    }

    @PostMapping("/finance/fund-requests/approve/{id}")
    public String approveFundRequest(@PathVariable("id") Integer id, HttpServletRequest request) {
        Integer userId = (Integer) request.getAttribute("userId");
        int currentYear = java.time.Year.now().getValue();

        fundRequestRepository.findById(id).ifPresent(fr -> {
            fr.setStatus("approved");
            fr.setReviewedBy(userId);
            fr.setReviewedAt(java.time.LocalDateTime.now());
            fundRequestRepository.save(fr);

            // NEW: Automatically update the Department's Budget 'spentAmount'
            if (fr.getDepartmentId() != null) {
                budgetRepository.findByDepartmentIdAndFiscalYear(fr.getDepartmentId(), currentYear)
                        .ifPresent(budget -> {
                            java.math.BigDecimal newSpent = budget.getSpentAmount().add(fr.getAmount());
                            budget.setSpentAmount(newSpent);
                            budget.setLastUpdated(java.time.LocalDateTime.now());
                            budgetRepository.save(budget);
                        });
            }
        });
        return "redirect:/finance/fund-requests";
    }

    @PostMapping("/finance/fund-requests/reject/{id}")
    public String rejectFundRequest(
            @PathVariable("id") Integer id,
            @RequestParam("reason") String reason,
            HttpServletRequest request) {

        Integer userId = (Integer) request.getAttribute("userId");

        fundRequestRepository.findById(id).ifPresent(fr -> {
            fr.setStatus("rejected");
            fr.setRejectionReason(reason);
            fr.setReviewedBy(userId);
            fr.setReviewedAt(java.time.LocalDateTime.now());
            fundRequestRepository.save(fr);
        });
        return "redirect:/finance/fund-requests";
    }

    // ==========================================
    // FINANCE: MANAGE PAYMENTS
    // ==========================================

    @GetMapping("/finance/payments")
    public String financeManagePayments(
            @RequestParam(value = "status", required = false, defaultValue = "all") String status,
            Model model, HttpServletRequest request) {

        loadUserIntoModel(model, request);

        // 1. Fetch raw payments
        List<Payment> rawPayments;
        if ("all".equalsIgnoreCase(status)) {
            rawPayments = paymentRepository.findAllByOrderByPaymentDateDesc();
        } else {
            rawPayments = paymentRepository.findByStatusOrderByPaymentDateDesc(status);
        }

        // 2. Map data safely for Thymeleaf
        List<Map<String, Object>> displayPayments = new ArrayList<>();
        for (Payment p : rawPayments) {
            Map<String, Object> pMap = new HashMap<>();
            pMap.put("paymentId", p.getPaymentId());
            pMap.put("amount", p.getAmount());
            pMap.put("paymentType", p.getPaymentType());
            pMap.put("status", p.getStatus());
            pMap.put("paymentDate", p.getPaymentDate());
            pMap.put("description", p.getDescription());

            // Safely fetch Complaint Title
            if (p.getComplaintId() != null) {
                pMap.put("complaintId", p.getComplaintId());
                complaintRepository.findById(p.getComplaintId())
                        .ifPresent(c -> pMap.put("complaintTitle", c.getTitle()));
            } else {
                pMap.put("complaintTitle", "General / Donation");
            }

            // Safely fetch Resident (Payer) Name
            if (p.getPayerId() != null) {
                userRepository.findById(p.getPayerId())
                        .ifPresent(u -> pMap.put("payerName", u.getFullName()));
            } else {
                pMap.put("payerName", "Anonymous");
            }

            displayPayments.add(pMap);
        }

        model.addAttribute("payments", displayPayments);
        model.addAttribute("currentFilter", status);

        return "pages/finance/payments";
    }

    @PostMapping("/finance/payments/approve/{id}")
    public String approvePayment(@PathVariable("id") Integer id) {
        paymentRepository.findById(id).ifPresent(p -> {
            p.setStatus("approved");
            paymentRepository.save(p);
        });
        return "redirect:/finance/payments";
    }

    @PostMapping("/finance/payments/reject/{id}")
    public String rejectPayment(@PathVariable("id") Integer id) {
        paymentRepository.findById(id).ifPresent(p -> {
            p.setStatus("rejected");
            paymentRepository.save(p);
        });
        return "redirect:/finance/payments";
    }
    // ==========================================
    // FINANCE: BUDGET OVERVIEW
    // ==========================================

    @GetMapping("/finance/budget")
    public String financeBudgetOverview(Model model, HttpServletRequest request) {
        loadUserIntoModel(model, request);

        int currentYear = java.time.Year.now().getValue();
        model.addAttribute("currentYear", currentYear);

        List<Department> departments = departmentRepository.findAll();
        model.addAttribute("departments", departments);

        List<Budget> allBudgets = budgetRepository.findAll();
        List<FundRequest> allRequests = fundRequestRepository.findAll();

        // 1. Calculate Summary Stats using your actual spentAmount field
        java.math.BigDecimal totalBudget = allBudgets.stream()
                .filter(b -> b.getFiscalYear() != null && b.getFiscalYear() == currentYear)
                .map(Budget::getAllocatedAmount)
                .filter(java.util.Objects::nonNull)
                .reduce(java.math.BigDecimal.ZERO, java.math.BigDecimal::add);

        java.math.BigDecimal totalSpent = allBudgets.stream()
                .filter(b -> b.getFiscalYear() != null && b.getFiscalYear() == currentYear)
                .map(Budget::getSpentAmount)
                .filter(java.util.Objects::nonNull)
                .reduce(java.math.BigDecimal.ZERO, java.math.BigDecimal::add);

        java.math.BigDecimal totalPending = allRequests.stream()
                .filter(fr -> "submitted".equalsIgnoreCase(fr.getStatus()) || "pending".equalsIgnoreCase(fr.getStatus()))
                .map(FundRequest::getAmount)
                .filter(java.util.Objects::nonNull)
                .reduce(java.math.BigDecimal.ZERO, java.math.BigDecimal::add);

        java.math.BigDecimal remaining = totalBudget.subtract(totalSpent);

        long utilizationPercentage = 0;
        if (totalBudget.compareTo(java.math.BigDecimal.ZERO) > 0) {
            utilizationPercentage = totalSpent.multiply(new java.math.BigDecimal(100))
                    .divide(totalBudget, java.math.RoundingMode.HALF_UP).longValue();
        }

        Map<String, Object> summary = new HashMap<>();
        summary.put("totalBudget", totalBudget);
        summary.put("totalSpent", totalSpent);
        summary.put("totalPending", totalPending);
        summary.put("remaining", remaining);
        summary.put("utilizationPercentage", Math.min(utilizationPercentage, 100)); // Cap at 100%
        model.addAttribute("summary", summary);

        // 2. Department Breakdown (Directly mapped using your repository method)
        List<Map<String, Object>> breakdowns = new ArrayList<>();
        for (Department dept : departments) {
            budgetRepository.findByDepartmentIdAndFiscalYear(dept.getDepartmentId(), currentYear)
                    .ifPresent(b -> {
                        Map<String, Object> deptMap = new HashMap<>();
                        deptMap.put("name", dept.getName());
                        deptMap.put("allocated", b.getAllocatedAmount());
                        deptMap.put("spent", b.getSpentAmount());
                        breakdowns.add(deptMap);
                    });
        }
        model.addAttribute("breakdowns", breakdowns);

        return "pages/finance/budget";
    }

    @PostMapping("/finance/budget/create")
    public String createBudget(
            @RequestParam("departmentId") Integer departmentId,
            @RequestParam("fiscalYear") Integer fiscalYear,
            @RequestParam("allocatedAmount") java.math.BigDecimal allocatedAmount) {

        // Smart save: Find existing budget to update it, OR create a new one
        Budget budget = budgetRepository.findByDepartmentIdAndFiscalYear(departmentId, fiscalYear)
                .orElse(new Budget());

        budget.setDepartmentId(departmentId);
        budget.setFiscalYear(fiscalYear);
        budget.setAllocatedAmount(allocatedAmount);

        if (budget.getBudgetId() == null) {
            budget.setSpentAmount(java.math.BigDecimal.ZERO);
        }

        budget.setLastUpdated(java.time.LocalDateTime.now());
        budgetRepository.save(budget);

        return "redirect:/finance/budget";
    }
}