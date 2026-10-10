package com.github.muehmar.gradle.openapi.issues.issue438;

import java.util.Objects;

/** Custom type for properties with {@code type: string, format: issue438username}. */
public class UserName {
  private final String value;

  private UserName(String value) {
    this.value = value;
  }

  public static UserName fromString(String value) {
    return new UserName(value);
  }

  public String getValue() {
    return value;
  }

  @Override
  public boolean equals(Object o) {
    if (o == null || getClass() != o.getClass()) return false;
    final UserName that = (UserName) o;
    return Objects.equals(value, that.value);
  }

  @Override
  public int hashCode() {
    return Objects.hashCode(value);
  }

  @Override
  public String toString() {
    return "UserName{" + "value=" + value + '}';
  }
}
