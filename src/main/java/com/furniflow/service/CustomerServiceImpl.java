package com.furniflow.service;

import com.furniflow.entity.Customer;
import com.furniflow.exception.ResourceNotFoundException;
import com.furniflow.repository.CustomerRepository;
import org.springframework.stereotype.Service;

import java.util.List;

@Service
public class CustomerServiceImpl implements CustomerService {

    @jakarta.persistence.PersistenceContext private jakarta.persistence.EntityManager em;
    private final CustomerRepository customerRepository;

    public CustomerServiceImpl(CustomerRepository customerRepository) {
        this.customerRepository = customerRepository;
    }

    @Override
    public Customer createCustomer(Customer customer) {
        if (customer.getCustomerId() != null) throw new IllegalArgumentException("New customers must not specify an existing ID");
        return customerRepository.save(customer);
    }

    @Override
    public List<Customer> getAllCustomers() {
        return customerRepository.findAll();
    }

    @Override
    public Customer getCustomerById(Long id) {
        return customerRepository.findById(id)
                .orElseThrow(() ->
                      new ResourceNotFoundException("Customer not found"));
    }

    @Override
    public Customer updateCustomer(Long id, Customer customer) {

        Customer existing = getCustomerById(id);

        existing.setName(customer.getName());
        existing.setPhone(customer.getPhone());
        existing.setEmail(customer.getEmail());
        existing.setAddress(customer.getAddress());

        return customerRepository.save(existing);
    }

    @Override
    @org.springframework.transaction.annotation.Transactional(isolation=org.springframework.transaction.annotation.Isolation.READ_COMMITTED)
    public void deleteCustomer(Long id) {
        Customer existing = em.find(Customer.class, id, jakarta.persistence.LockModeType.PESSIMISTIC_WRITE);
        if (existing == null) throw new ResourceNotFoundException("Customer not found");
        for (String query : List.of(
                "select count(o) from Order o where o.customer.customerId = :id",
                "select count(q) from Quotation q where q.customer.customerId = :id")) {
            if (em.createQuery(query, Long.class).setParameter("id", id).getSingleResult() > 0)
                throw new IllegalArgumentException("Cannot delete a customer with sales order or quotation history");
        }
        try {
            customerRepository.delete(existing);
            customerRepository.flush();
        } catch (org.springframework.dao.DataIntegrityViolationException ex) {
            throw new IllegalArgumentException("Cannot delete this customer because other records refer to it", ex);
        }
    }
}