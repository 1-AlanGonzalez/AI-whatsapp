package com.whatsapp.ai.wsBot.dto;

import lombok.Getter;
import lombok.Setter;

@Getter@Setter
public class MessageDTO {
    
    private String from;
    private String msgId;
    private String msgBody;

    public MessageDTO(String from, String msgId, String msgBody) {
        this.from = from;
        this.msgId = msgId;
        this.msgBody = msgBody;
    }


}
