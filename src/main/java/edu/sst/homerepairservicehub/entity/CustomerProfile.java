package edu.sst.homerepairservicehub.entity;

import jakarta.persistence.CollectionTable;
import jakarta.persistence.Column;
import jakarta.persistence.ElementCollection;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.Table;

import java.util.LinkedHashSet;
import java.util.Set;

/**
 * A customer who posts repair requests. The description holds the general
 * service area; the tags are area tags such as "north-district".
 */
@Entity
@Table(name = "customer_profile")
public class CustomerProfile {

	@Id
	@GeneratedValue(strategy = GenerationType.IDENTITY)
	private Long id;

	@Column(nullable = false, length = 120)
	private String name;

	/** Unique contact email. Case-insensitive uniqueness is enforced in the service. */
	@Column(nullable = false, unique = true, length = 254)
	private String email;

	@Column(nullable = false, length = 1000)
	private String description;

	@ElementCollection
	@CollectionTable(name = "customer_profile_tags", joinColumns = @JoinColumn(name = "profile_id"))
	@Column(name = "tag", nullable = false, length = 50)
	private Set<String> tags = new LinkedHashSet<>();

	public CustomerProfile() {
	}

	public Long getId() {
		return id;
	}

	public String getName() {
		return name;
	}

	public void setName(String name) {
		this.name = name;
	}

	public String getEmail() {
		return email;
	}

	public void setEmail(String email) {
		this.email = email;
	}

	public String getDescription() {
		return description;
	}

	public void setDescription(String description) {
		this.description = description;
	}

	public Set<String> getTags() {
		return tags;
	}

	public void setTags(Set<String> tags) {
		this.tags = tags;
	}
}
