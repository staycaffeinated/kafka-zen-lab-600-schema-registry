package zen.kafka.domain.shared;

public interface Mapper<FROM, TO> {
    TO map(FROM from);
}
