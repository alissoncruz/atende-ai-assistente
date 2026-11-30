package com.atendeai.whatsapp.domain.model;

public enum AttendanceMode {
  BOT,
  HUMAN;

  public static AttendanceMode fromStored(String value) {
    if ("human".equals(value)) {
      return HUMAN;
    }
    if ("bot".equals(value)) {
      return BOT;
    }
    throw new IllegalArgumentException("modo de atendimento desconhecido");
  }

  public String stored() {
    return this == HUMAN ? "human" : "bot";
  }
}
