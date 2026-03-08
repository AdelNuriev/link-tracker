package backend.academy.linktracker.scrapper.service;

import backend.academy.linktracker.scrapper.dto.service.ReturningLinkResponse;
import backend.academy.linktracker.scrapper.dto.service.TrackLinkRequest;
import backend.academy.linktracker.scrapper.dto.service.UntrackLinkRequest;
import backend.academy.linktracker.scrapper.model.Link;
import backend.academy.linktracker.scrapper.repository.LinkRepository;
import java.time.OffsetDateTime;
import java.util.ArrayList;
import java.util.List;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

@Slf4j
@Service
@RequiredArgsConstructor
public class LinkService {

    private final LinkRepository linkRepository;

    public ReturningLinkResponse trackLink(TrackLinkRequest request) {
        log.info("Tracking link: {}", request);

        Link link = new Link(
                (long) (linkRepository.getLinks().size() + 1),
                request.link(),
                request.tags(),
                OffsetDateTime.now(),
                OffsetDateTime.now());

        log.info("Created link object: {}", link);

        linkRepository.add(link);
        return new ReturningLinkResponse(link.getId(), link.getUrl(), link.getTags());
    }

    public ReturningLinkResponse untrackLink(UntrackLinkRequest request) {
        Link link = linkRepository.getLinkByUrl(request.link()).orElse(null);
        linkRepository.remove(link);
        return new ReturningLinkResponse(link.getId(), link.getUrl(), link.getTags());
    }

    public List<ReturningLinkResponse> listLinks() {
        List<ReturningLinkResponse> returningLinks = new ArrayList<>();
        for (Link link : linkRepository.getLinks()) {
            log.debug("Processing link from repo: {}", link);
            returningLinks.add(new ReturningLinkResponse(link.getId(), link.getUrl(), link.getTags()));
        }
        log.info("Returning {} links from service", returningLinks.size());
        return returningLinks;
    }
}
