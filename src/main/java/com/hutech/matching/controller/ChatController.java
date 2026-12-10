package com.hutech.matching.controller;

import com.hutech.matching.exception.BusinessException;
import com.hutech.matching.exception.ResourceNotFoundException;
import com.hutech.matching.service.ChatGifs;
import com.hutech.matching.service.ChatSend;
import com.hutech.matching.service.ChatService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.messaging.handler.annotation.MessageExceptionHandler;
import org.springframework.messaging.handler.annotation.MessageMapping;
import org.springframework.messaging.handler.annotation.Payload;
import org.springframework.security.core.Authentication;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

import java.security.Principal;

@Controller
@RequestMapping("/chat")
public class ChatController {

    @Autowired
    private ChatService chatService;

    @GetMapping
    public String inbox(Authentication authentication, Model model) {
        model.addAttribute("threads", chatService.inbox(authentication.getName()));
        return "chat/inbox";
    }

    @GetMapping("/{userId}")
    public String thread(@PathVariable Long userId, Authentication authentication, Model model,
                         RedirectAttributes ra) {
        try {
            model.addAttribute("thread", chatService.open(authentication.getName(), userId));
            model.addAttribute("gifs", ChatGifs.all());
            return "chat/thread";
        } catch (BusinessException | ResourceNotFoundException ex) {
            ra.addFlashAttribute("error", ex.getMessage());
            return "redirect:/chat";
        }
    }

    @MessageMapping("/chat.send")
    public void send(@Payload ChatSend command, Principal principal) {
        if (principal == null || command == null) {
            return;
        }
        chatService.send(principal.getName(), command.getRecipientId(), command.getBody());
    }

    @MessageExceptionHandler({BusinessException.class, ResourceNotFoundException.class})
    public void onChatError(RuntimeException ex, Principal principal) {
        if (principal != null) {
            chatService.notifyError(principal.getName(), ex.getMessage());
        }
    }
}
