package backend.academy.linktracker.scrapper.repository;

import backend.academy.linktracker.scrapper.model.Link;
import java.util.List;
import java.util.Optional;
import java.util.concurrent.CopyOnWriteArrayList;
import org.springframework.stereotype.Component;

@Component
public class LinkRepository {

    private final List<Link> links;

    public LinkRepository() {
        links = new CopyOnWriteArrayList<>();
    }

    public void add(Link link) {
        links.add(link);
    }

    public void remove(Link link) {
        links.remove(link);
    }

    public void removeByUrl(String url) {
        links.removeIf(link -> link.getUrl().equals(url));
    }

    public List<Link> getLinks() {
        return links;
    }

    public void update(Link updatedLink) {
        for (int i = 0; i < links.size(); i++) {
            Link existingLink = links.get(i);
            if (existingLink.getId().equals(updatedLink.getId())) {
                links.set(i, updatedLink);
                return;
            }
        }
        links.add(updatedLink);
    }

    public Optional<Link> getLinkByUrl(String url) {
        return links.stream().filter(link -> link.getUrl().equals(url)).findFirst();
    }
}
