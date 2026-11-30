package com.atendeai.whatsapp.application.port.out;

public interface WhatsAppSender {

  String send(String phoneNumberId, String customerWaId, String text);
}
