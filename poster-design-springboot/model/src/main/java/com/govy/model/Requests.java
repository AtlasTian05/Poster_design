package com.govy.model;
import jakarta.validation.constraints.*;import java.math.BigDecimal;import java.time.LocalDateTime;import java.util.List;
public final class Requests {
 public record ManagedUser(@NotNull @Pattern(regexp="[a-zA-Z0-9_]{4,24}") String username,@NotNull @Size(min=8,max=72) String password,@NotBlank @Size(max=30) String displayName,@NotNull @Pattern(regexp="PARTICIPANT|JUDGE") String role){}
 public record Enabled(@NotNull Boolean enabled){}
 public record Featured(@NotNull Boolean featured){}
 public record Audit(@NotNull @Pattern(regexp="APPROVED|REJECTED") String status,@NotNull @Size(max=500) String comment){}
 public record Award(@NotNull @Size(max=40) String label){}
 public record Announcement(@NotNull @Positive Long competitionId,@NotBlank @Size(max=80) String title,@NotBlank @Size(max=3000) String content,@NotNull Boolean published){}
 public record TeamName(@NotBlank @Size(max=40) String name){}
 public record TeamJoin(@NotNull @Pattern(regexp="[a-fA-F0-9]{16}") String code){}
 public record Login(@NotBlank String username,@NotBlank String password){}
 public record Register(@NotNull @Pattern(regexp="[a-zA-Z0-9_]{4,24}") String username,@NotNull @Size(min=8,max=72) String password,@NotBlank @Size(max=30) String displayName){}
 public record Competition(@NotBlank @Size(max=80) String title,@NotBlank @Size(max=20) String category,@NotBlank @Size(max=3000) String description,@NotNull LocalDateTime deadline,@NotNull @Positive Long coverId){}
 public record Work(@NotBlank @Size(max=80) String title,@NotBlank @Size(max=1500) String description,@NotNull @Positive Long fileId){}
 public record Score(@NotNull @DecimalMin("0") @DecimalMax("100") @Digits(integer=3,fraction=2) BigDecimal score,@NotBlank @Size(max=1000) String comment){}
 public record Assign(@NotNull @Size(min=2,max=2) List<@NotNull @Positive Long> judgeIds){}
}
