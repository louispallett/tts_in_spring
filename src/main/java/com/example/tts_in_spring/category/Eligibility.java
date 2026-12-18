package com.example.tts_in_spring.category;

public enum Eligibility {
	MALE, FEMALE, MIXED, OPEN;
	
	public boolean accepts(boolean male) {
		return switch (this) {
			case MALE -> male;
			case FEMALE -> !male;
			case MIXED, OPEN -> true;
		};
	}
}
