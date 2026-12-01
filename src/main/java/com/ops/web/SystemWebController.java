package com.ops.web;

import com.ops.core.audit.AuditService;
import com.ops.core.job.DatabaseScheduler;
import com.ops.core.job.JobService;
import com.ops.modelhub.AgentRegistrationRequest;
import com.ops.modelhub.AgentService;
import com.ops.modelhub.ModelhubService;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

@Controller
@RequestMapping("/system")
public class SystemWebController {
    private final JobService jobService;
    private final DatabaseScheduler scheduler;
    private final AuditService auditService;
    private final AgentService agentService;
    private final ModelhubService modelhubService;

    public SystemWebController(JobService jobService, DatabaseScheduler scheduler, AuditService auditService,
                               AgentService agentService, ModelhubService modelhubService) {
        this.jobService = jobService;
        this.scheduler = scheduler;
        this.auditService = auditService;
        this.agentService = agentService;
        this.modelhubService = modelhubService;
    }

    @GetMapping public String index(Model model) {
        model.addAttribute("jobs", jobService.recentJobs());
        model.addAttribute("schedules", scheduler.all());
        model.addAttribute("audits", auditService.recent());
        model.addAttribute("agents", agentService.all());
        model.addAttribute("scorecard", modelhubService.scorecard());
        return "system/index";
    }

    @PostMapping("/agents") public String register(@RequestParam String name, @RequestParam String modelName,
                                                    RedirectAttributes attributes) {
        var registration = agentService.register(new AgentRegistrationRequest(name, modelName));
        attributes.addFlashAttribute("newAgentToken", registration.token());
        return "redirect:/system";
    }
}
