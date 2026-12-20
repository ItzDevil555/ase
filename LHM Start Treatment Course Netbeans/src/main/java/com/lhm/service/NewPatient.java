package com.lhm.service;

import com.lhm.model.ChannelType;

/** Details captured at the desk when the client is not found. */
public record NewPatient(String name, String email, String phone, ChannelType channel, String... allergies) {
}
