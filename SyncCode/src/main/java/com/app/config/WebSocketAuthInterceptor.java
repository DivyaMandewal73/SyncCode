package com.app.config;

import com.app.util.security.JWTHelper;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.messaging.Message;
import org.springframework.messaging.MessageChannel;
import org.springframework.messaging.simp.stomp.StompCommand;
import org.springframework.messaging.simp.stomp.StompHeaderAccessor;
import org.springframework.messaging.support.ChannelInterceptor;
import org.springframework.messaging.support.MessageHeaderAccessor;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.security.core.userdetails.UserDetailsService;
import org.springframework.stereotype.Component;

@Component
public class WebSocketAuthInterceptor implements ChannelInterceptor {

    // Helper class to parse and validate JWT tokens.
    @Autowired
    private JWTHelper jwtHelper;

    // Spring Security service that loads user details by username.
    @Autowired
    private UserDetailsService userDetailsService;

    @Override
    public Message<?> preSend(Message<?> message, MessageChannel channel) {
        // Called before the message is actually sent to the channel.
        // We can inspect or modify the message headers here.

        StompHeaderAccessor accessor = MessageHeaderAccessor.getAccessor(message, StompHeaderAccessor.class);

        // We only want to authenticate when the client first connects over WebSocket.
        if (StompCommand.CONNECT.equals(accessor.getCommand())) {

            // Read the Authorization header sent during STOMP CONNECT.
            String token = accessor.getFirstNativeHeader("Authorization");

            // The client must send a Bearer JWT token in this header.
            if (token == null || !token.startsWith("Bearer ")) {
                throw new IllegalArgumentException("No JWT token found in WebSocket CONNECT headers");
            }

            // Remove the "Bearer " prefix to get the raw JWT string.
            token = token.substring(7);

            // Extract the username from the JWT token.
            String username = jwtHelper.getUsernameFromToken(token);

            // Load the full UserDetails from the security user store.
            UserDetails userDetails = userDetailsService.loadUserByUsername(username);

            // Create a Spring Security authentication object with the user's authorities.
            UsernamePasswordAuthenticationToken auth =
                    new UsernamePasswordAuthenticationToken(userDetails, null, userDetails.getAuthorities());

            // Attach the authenticated user to the WebSocket session.
            accessor.setUser(auth);
        }

        // Continue sending the message normally.
        return message;
    }
}

