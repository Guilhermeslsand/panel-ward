package br.com.panelward.modules.targets.service;

import java.time.Clock;
import java.util.List;
import java.util.UUID;

import org.hibernate.exception.ConstraintViolationException;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import br.com.panelward.modules.targets.entity.Target;
import br.com.panelward.modules.targets.entity.TargetType;
import br.com.panelward.modules.targets.repository.TargetRepository;
import br.com.panelward.modules.targets.schema.CreateTargetRequest;
import br.com.panelward.modules.targets.schema.TargetResponse;
import br.com.panelward.modules.targets.schema.UpdateTargetRequest;
import br.com.panelward.shared.exception.ConflictException;
import br.com.panelward.shared.exception.ResourceNotFoundException;

@Service
@Transactional(readOnly = true)
public class TargetService {

    private static final String ACTIVE_UNIQUE_INDEX = "uq_targets_activate_indicator_year";
    private final TargetRepository repository;
    private final Clock clock;

    private Target findActivate(UUID id) {
        return repository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Meta não encontrada"));
    }

    private void ensureAvailable(TargetType type, int year, UUID currentId) {
        repository.findByIndicatorTypeAndYear(type, year)
                .filter(existing -> !existing.getId().equals(currentId))
                .ifPresent(existing -> {
                    throw duplicate(type, year);
                });
    }

    private RuntimeException translateConstraint(DataIntegrityViolationException exception, Target target) {
        for (Throwable cause = exception; cause != null; cause = cause.getCause()) {
            if (cause instanceof ConstraintViolationException violation
                && ACTIVE_UNIQUE_INDEX.equals(violation.getConstraintName())){
                    return duplicate(target.getIndicatorType(), target.getYear());
                }    
        }    
        return exception;
    }

    private ConflictException duplicate(TargetType type, int year) {
        return new ConflictException("Já existe uma meta ativa para "+ type + " no ano " + year);
    }

    public TargetService(TargetRepository repository, Clock clock) {
        this.repository = repository;
        this.clock = clock;
    }

    public List<TargetResponse> list(int year) {
        return repository.findAllByYearOrderByIndicatorTypeAsc(year)
                .stream()
                .map(target -> TargetResponse.from(target))
                .toList();
    }

    @Transactional
    public TargetResponse create(CreateTargetRequest request) {
        Target target = new Target(
            request.indicatorType(),
            request.value(),
            request.year()
        );

        ensureAvailable(target.getIndicatorType(), target.getYear(), null);

        try {
            return TargetResponse.from(repository.saveAndFlush(target));
        } catch (DataIntegrityViolationException exception) {
            throw translateConstraint(exception, target);
        }
    }

    @Transactional
    public TargetResponse update(UUID id, UpdateTargetRequest request){
        Target target = findActivate(id);
        ensureAvailable(target.getIndicatorType(), request.year(), id);
        target.change(request.value(), request.year());
        try {
            // A entidade já está gerenciada. Flush antecipa a restrição do banco.
            repository.flush();
        } catch (DataIntegrityViolationException exception) {
            throw translateConstraint(exception, target);
        }

        return TargetResponse.from(target);
    }

    @Transactional
    public void delete(UUID id) {
        Target target = findActivate(id);
        target.markDeleted(clock.instant());
        // Dirty checking executa UPDATE no flush/commit. Não usar deleteById.
    }
}
