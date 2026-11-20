ROCQ ?= $(HOME)/.opam/default/bin/rocq

.PHONY: compile clear

compile: proofs/Pattern.vo

proofs/Beat.vo: proofs/Beat.v
	cd proofs && $(ROCQ) compile Beat.v

proofs/Pattern.vo: proofs/Pattern.v proofs/Beat.vo
	cd proofs && $(ROCQ) compile Pattern.v

clear:
	$(RM) proofs/Beat.vo proofs/Beat.glob proofs/.Beat.aux \
		proofs/Pattern.vo proofs/Pattern.glob proofs/.Pattern.aux \
		proofs/beat.vo proofs/beat.glob proofs/.beat.aux \
		proofs/pattern.vo proofs/pattern.glob proofs/.pattern.aux \
		proofs/*.vok proofs/*.vos
