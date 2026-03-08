package backend.academy.linktracker.scrapper.model;

import java.time.OffsetDateTime;
import java.util.List;
import lombok.AllArgsConstructor;
import lombok.EqualsAndHashCode;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;
import lombok.ToString;

@Getter
@Setter
@ToString
@EqualsAndHashCode
@NoArgsConstructor
@AllArgsConstructor
public class Link {
    private Long id;
    private String url;
    private List<String> tags;
    private OffsetDateTime checkedAt;
    private OffsetDateTime updatedAt;
}
