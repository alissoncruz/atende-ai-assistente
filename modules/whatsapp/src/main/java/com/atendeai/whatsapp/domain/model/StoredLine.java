package com.atendeai.whatsapp.domain.model;

public record StoredLine(String direction, String body) {

  public StoredLine {
    if (direction == null || direction.isBlank() || body == null) {
      throw new IllegalArgumentException("linha incompleta");
    }
  }
}
