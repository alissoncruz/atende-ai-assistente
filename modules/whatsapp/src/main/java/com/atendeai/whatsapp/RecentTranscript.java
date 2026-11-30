package com.atendeai.whatsapp;

import java.util.List;
import java.util.UUID;

public interface RecentTranscript {

  List<String> latest(UUID tenantId, UUID conversationId, int maxMessages, int maxCharacters);
}
