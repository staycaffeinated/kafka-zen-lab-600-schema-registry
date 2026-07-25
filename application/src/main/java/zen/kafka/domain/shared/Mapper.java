package zen.kafka.domain.shared;

@SuppressWarnings({"java:S119" // allow FROM/TO as the type names
})
public interface Mapper<FROM, TO> {
    TO map(FROM from);
}
