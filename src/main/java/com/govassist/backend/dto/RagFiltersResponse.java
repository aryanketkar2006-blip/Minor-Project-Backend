
package com.govassist.backend.dto;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import com.fasterxml.jackson.annotation.JsonProperty;

import java.util.List;

@JsonIgnoreProperties(ignoreUnknown = true)
public class RagFiltersResponse {

    private List<StateCount> states;

    private List<String> categories;

    @JsonProperty("govt_types")
    private List<String> govtTypes;

    private List<String> employments;

    public RagFiltersResponse() {
    }

    public List<StateCount> getStates() {
        return states;
    }

    public void setStates(List<StateCount> states) {
        this.states = states;
    }

    public List<String> getCategories() {
        return categories;
    }

    public void setCategories(List<String> categories) {
        this.categories = categories;
    }

    public List<String> getGovtTypes() {
        return govtTypes;
    }

    public void setGovtTypes(List<String> govtTypes) {
        this.govtTypes = govtTypes;
    }

    public List<String> getEmployments() {
        return employments;
    }

    public void setEmployments(List<String> employments) {
        this.employments = employments;
    }

    @JsonIgnoreProperties(ignoreUnknown = true)
    public static class StateCount {

        private String state;
        private Integer schemes;

        public StateCount() {
        }

        public String getState() {
            return state;
        }

        public void setState(String state) {
            this.state = state;
        }

        public Integer getSchemes() {
            return schemes;
        }

        public void setSchemes(Integer schemes) {
            this.schemes = schemes;
        }
    }
}
