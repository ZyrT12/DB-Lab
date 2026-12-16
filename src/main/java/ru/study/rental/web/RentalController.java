package ru.study.rental.web;

import jakarta.validation.Valid;
import jakarta.validation.constraints.*;
import java.math.BigDecimal;
import java.util.List;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;
import ru.study.rental.dto.*;
import ru.study.rental.model.ContractStatus;
import ru.study.rental.redis.*;
import ru.study.rental.service.*;

@RestController
@RequestMapping("/api")
public class RentalController {
    private final BranchCatalogService catalog;
    private final RentalService rental;
    private final ContractRateLimiter limiter;
    private final CarRatingService rating;
    public RentalController(BranchCatalogService catalog, RentalService rental, ContractRateLimiter limiter, CarRatingService rating) {
        this.catalog = catalog; this.rental = rental; this.limiter = limiter; this.rating = rating;
    }
    public record AddressRequest(@NotBlank @Size(max = 255) String address) {}
    public record CostRequest(@NotNull @Positive @Digits(integer = 10, fraction = 2) BigDecimal totalCost) {}
    @GetMapping("/branches") public BranchDirectory branches() { return catalog.getDirectory(); }
    @PutMapping("/branches/{id}") public BranchDirectory.BranchCard updateBranch(@PathVariable Long id, @Valid @RequestBody AddressRequest req) {
        return catalog.updateAddress(id, req.address());
    }
    @GetMapping("/contracts") public List<ContractDto> contracts() { return rental.getContracts(); }
    @GetMapping("/contracts/search") public List<Long> search(@RequestParam(required=false) String clientName, @RequestParam(required=false) ContractStatus status) {
        return rental.findContractIds(clientName, status);
    }
    @PostMapping("/contracts") @ResponseStatus(HttpStatus.CREATED)
    public ContractDto create(@Valid @RequestBody ContractRequest request) {
        if (!request.endDate().isAfter(request.startDate())) throw new IllegalArgumentException("Дата окончания должна быть позже даты начала");
        if (!limiter.tryAcquire(request.clientId())) throw new RateLimitException();
        return rental.createContract(request);
    }
    @PutMapping("/contracts/{id}/cost") public ContractDto updateCost(@PathVariable Long id, @Valid @RequestBody CostRequest req) {
        return rental.changeTotalCost(id, req.totalCost());
    }
    @GetMapping("/rating/cars/top") public List<CarRatingService.RatingEntry> top(@RequestParam(defaultValue="3") int limit) { return rating.top(limit); }
    @GetMapping("/rating/cars/{id}/rank") public CarRatingService.RatingEntry position(@PathVariable Long id) { return rating.position(id); }
    @GetMapping("/summary") public DatabaseSummary summary() { return rental.getSummary(); }
}
