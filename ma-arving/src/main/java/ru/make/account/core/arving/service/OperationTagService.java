package ru.make.account.core.arving.service;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.apache.commons.collections4.CollectionUtils;
import org.springframework.stereotype.Service;
import ru.make.account.core.arving.exception.ProcessException;
import ru.make.account.core.arving.repository.OperationTagRepository;
import ru.make.account.core.arving.web.dto.operation.OperationTagDto;
import ru.make.account.core.arving.web.mapper.OperationTagMapper;

import java.util.List;
import java.util.Objects;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
@Slf4j
public class OperationTagService {
    private final AccountService accountService;

    private final OperationTagMapper mapper;
    private final OperationTagRepository repository;

    public OperationTagDto saveTag(OperationTagDto tag) {
        log.info("создание тега операции");
        if (Objects.isNull(tag.getAccountId()))
            throw new ProcessException("Счёт тега не указан");
        checkAccess(tag.getAccountId());

        if (Objects.nonNull(tag.getId())) {
            // Не доверяем id из тела: repository.save с не-null id сделал бы merge чужой строки.
            var existing = repository.findById(tag.getId())
                    .orElseThrow(() -> new ProcessException("Тег не найден"));
            checkAccess(existing.getAccountId());
            if (!existing.getAccountId().equals(tag.getAccountId()))
                throw new ProcessException("Тег не принадлежит счёту");
            return mapper.toDto(existing);
        }
        if (Objects.isNull(tag.getName()))
            throw new ProcessException("Название тега не указано");

        tag.setName(tag.getName().toLowerCase());
        var tags = repository.findAllByNameAndAccountId(tag.getName(), tag.getAccountId());
        if (CollectionUtils.isNotEmpty(tags)) {
            var result = mapper.toDto(tags.getFirst());
            log.info("тег {} уже создан ранее {}", result.getName(), result.getId());
            return result;
        }

        var result = repository.save(mapper.toEntity(tag));
        log.info("создан тег {}", result.getId());
        return mapper.toDto(result);
    }

    public List<OperationTagDto> getTags(Long accountId) {
        log.info("получение тегов по счёту {}", accountId);
        checkAccess(accountId);

        return repository.findAllByAccountId(accountId).stream()
                .map(mapper::toDto)
                .collect(Collectors.toList());
    }

    public OperationTagDto getTagById(Long tagId) {
        log.info("получение тега по ID {}", tagId);
        var result = repository.findById(tagId)
                .orElseThrow(() -> new ProcessException("Тег не найден"));
        checkAccess(result.getAccountId());
        return mapper.toDto(result);
    }

    public OperationTagDto getTagByName(Long accountId, String tagName) {
        checkAccess(accountId);
        var result = repository.findAllByNameAndAccountId(tagName, accountId);
        if (CollectionUtils.isEmpty(result))
            return null;
        return mapper.toDto(result.getFirst());
    }

    private void checkAccess(Long accountId) {
        accountService.checkAccessToAccount(accountId);
    }

}
