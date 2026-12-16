package com.furniflow.service;
import com.furniflow.exception.ResourceNotFoundException;
import com.furniflow.entity.Customer;
import com.furniflow.entity.Quotation;

import com.furniflow.repository.CustomerRepository;
import com.furniflow.repository.QuotationRepository;
import org.springframework.stereotype.Service;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.access.AccessDeniedException;

import java.util.List;

@Service
public class QuotationServiceImpl implements QuotationService {

    private final QuotationRepository quotationRepository;
    private final CustomerRepository customerRepository;
    private final com.furniflow.repository.ProductRepository products;

    public QuotationServiceImpl(
            QuotationRepository quotationRepository,
            CustomerRepository customerRepository, com.furniflow.repository.ProductRepository products) {

        this.quotationRepository = quotationRepository;
        this.customerRepository = customerRepository;
        this.products = products;
    }

    private void validateTerms(Quotation q){
        if(q.getLines()!=null&&!q.getLines().isEmpty()){
            q.setFulfillmentMethod(SalesTerms.method(q.getFulfillmentMethod()));
            q.setDeliveryCharge(SalesTerms.fee(q.getFulfillmentMethod(),q.getDeliveryCharge()));
            q.setEstimatedPrice(SalesTerms.quoteTotal(q.getLines(),q.getFulfillmentMethod(),q.getDeliveryCharge()));
            if("APPROVED".equals(q.getStatus()) && q.getValidUntil().isBefore(java.time.LocalDate.now()))throw new IllegalArgumentException("Cannot approve an expired quotation");
            // Lock products in a stable order until the quotation is saved, so unused-product deletion cannot race scalar quotation references.
            for (Long productId : q.getLines().stream().map(l -> l.getProductId()).distinct().sorted().toList()) {
                products.findByIdForUpdate(productId).orElseThrow(() -> new IllegalArgumentException("Product not found: " + productId));
            }
        } else if(q.getFulfillmentMethod()!=null||q.getDeliveryCharge()!=null){
            throw new IllegalArgumentException("Add furniture lines for new quotation terms");
        }
        if(q.getStatus()!=null&&!q.getStatus().isBlank()&&!java.util.Set.of("DRAFT","PENDING","APPROVED","REJECTED").contains(q.getStatus()))throw new IllegalArgumentException("Invalid quotation status");
    }

    private void requireAdministratorForApproval(String status) {
        if (!"APPROVED".equals(status)) return;
        var auth = SecurityContextHolder.getContext().getAuthentication();
        if (auth == null || auth.getAuthorities().stream()
                .noneMatch(authority -> "ROLE_ADMIN".equals(authority.getAuthority()))) {
            throw new AccessDeniedException("Only an administrator can approve quotations");
        }
    }

    @Override
    @org.springframework.transaction.annotation.Transactional
    public Quotation createQuotation(Quotation quotation) {
        if(quotation.getQuotationId()!=null)throw new IllegalArgumentException("A new quotation cannot specify an existing quotation ID");

        if (quotation.getCustomer() == null ||
                quotation.getCustomer().getCustomerId() == null) {

            throw new RuntimeException("Customer is required");
        }

        Long customerId = quotation.getCustomer().getCustomerId();

        Customer customer = customerRepository.findById(customerId)
                .orElseThrow(() ->
                        new ResourceNotFoundException("Customer not found"));

        quotation.setCustomer(customer);

        if (quotation.getQuotationDate() == null) {
            throw new ResourceNotFoundException("Quotation not found");
        }

        if (quotation.getValidUntil() == null) {
            throw new RuntimeException("Valid until date is required");
        }

        if (quotation.getValidUntil()
                .isBefore(quotation.getQuotationDate())) {

            throw new RuntimeException(
                    "Valid until date cannot be before quotation date");
        }

        validateTerms(quotation);
        if (quotation.getEstimatedPrice() == null ||
                quotation.getEstimatedPrice().signum() < 0) {

            throw new RuntimeException(
                    "Estimated price must be zero or greater");
        }

        if (quotation.getStatus() == null ||
                quotation.getStatus().isBlank()) {

            quotation.setStatus("DRAFT");
        }

        requireAdministratorForApproval(quotation.getStatus());
        return quotationRepository.save(quotation);
    }

    @Override
    public List<Quotation> getAllQuotations() {
        return quotationRepository.findAll();
    }

    @Override
    public Quotation getQuotationById(Long id) {

        return quotationRepository.findById(id)
                .orElseThrow(() ->
                        new ResourceNotFoundException("Quotation not found"));
    }

    @Override
    @org.springframework.transaction.annotation.Transactional
    public Quotation updateQuotation(
            Long id,
            Quotation quotation) {

        Quotation existing = quotationRepository.findByIdForUpdate(id).orElseThrow(()->new ResourceNotFoundException("Quotation not found"));
        if ("APPROVED".equals(existing.getStatus()) || "REJECTED".equals(existing.getStatus()))
            throw new IllegalArgumentException("Approved and rejected quotations are locked. Create a new quotation for changes.");
        requireAdministratorForApproval(quotation.getStatus());

        if (quotation.getQuotationDate() != null) existing.setQuotationDate(quotation.getQuotationDate());
        if (quotation.getFurnitureDetails() != null) existing.setFurnitureDetails(quotation.getFurnitureDetails());
        if (quotation.getEstimatedPrice() != null) existing.setEstimatedPrice(quotation.getEstimatedPrice());
        if (quotation.getValidUntil() != null) existing.setValidUntil(quotation.getValidUntil());
        if (quotation.getStatus() != null) existing.setStatus(quotation.getStatus());
        existing.setReferenceImage(quotation.getReferenceImage());
        existing.setTermsAndConditions(quotation.getTermsAndConditions());

        if (quotation.getCustomer() != null &&
                quotation.getCustomer().getCustomerId() != null) {

            Customer customer = customerRepository.findById(
                    quotation.getCustomer().getCustomerId()
            ).orElseThrow(() ->
                   new ResourceNotFoundException("Customer not found"));

            existing.setCustomer(customer);
        }

        if(quotation.getLines()!=null&&!quotation.getLines().isEmpty()) existing.setLines(new java.util.ArrayList<>(quotation.getLines()));
        if(quotation.getFulfillmentMethod()!=null)existing.setFulfillmentMethod(quotation.getFulfillmentMethod());
        if(quotation.getDeliveryCharge()!=null)existing.setDeliveryCharge(quotation.getDeliveryCharge());
        validateTerms(existing);
        if (existing.getValidUntil().isBefore(existing.getQuotationDate()))
            throw new IllegalArgumentException("Validity date cannot be before the quotation date");
        if (existing.getEstimatedPrice().signum() < 0)
            throw new IllegalArgumentException("Estimated price cannot be negative");
        return quotationRepository.save(existing);
    }

    @Override
    @org.springframework.transaction.annotation.Transactional
    public void deleteQuotation(Long id) {
        Quotation existing = quotationRepository.findByIdForUpdate(id).orElseThrow(()->new ResourceNotFoundException("Quotation not found"));

        if (!"DRAFT".equals(existing.getStatus()))
            throw new IllegalArgumentException("Only draft quotations can be deleted; preserve approved quotation history");
        quotationRepository.delete(existing);
    }
}