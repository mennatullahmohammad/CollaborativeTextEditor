package com.collaborativetexteditor.menna.backend;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/session")
public class SessionController {

    @Autowired
    private SessionManager sessionManager;

    @PostMapping("/create")
    public String[] createSession(){
        return sessionManager.createSession();
    }

    @GetMapping("/{code}/exists")
    public boolean sessionExists(@PathVariable("code") String code){
        return sessionManager.codeExists(code);
    }
}
